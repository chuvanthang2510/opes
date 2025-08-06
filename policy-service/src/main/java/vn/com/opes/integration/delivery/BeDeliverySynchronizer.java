package vn.com.opes.integration.delivery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.policies.dao.domain.PolBeDeliveryImage;
import vn.com.opes.policies.dao.enums.EventSignal;
import vn.com.opes.policies.dao.repos.*;
import vn.com.opes.policies.service.events.PolicyEventSignalConsumer;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.Date;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BeDeliverySynchronizer implements PolicyEventSignalConsumer {
    private static final String DATE_PATTERN = "dd-MM-yyyy HH:mm:ss";
    private static final String SYNC_TOPIC = "KAFKA_BE_DELIVERY_SYNC_TOPIC";
    @Value("${begroup.delivery.domain}")
    private String apiDomain;
    @Value("${begroup.delivery.synchronizable:false}")
    private boolean synchronizable;

    private final HttpClientService httpClientService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final PolBeDeliveryRepo polBeDeliveryRepo;
    private final PolBeDeliveryPlaceRepo polBeDeliveryPlaceRepo;
    private final PolBeDeliveryImageRepo polBeDeliveryImageRepo;
    private final PolASumRepo polASumRepo;

    @Override
    public void issueEvent(String progCode, String funcName, EventSignal signal, Long polSumId, Long changeId) {
        if (!synchronizable) return;

        if ("PROG_BE_DELIVERY".equals(progCode)
                && (("CREATE".equals(funcName) && signal == EventSignal.ACTIVE_POLICY)
                || ("BE_ENDTRIP_UPDATE".equals(funcName) && signal == EventSignal.APPLY_CHANGE_POLICY))) {
            sendTripToSyncQueue(polSumId);
        }
    }

    @KafkaListener(id = SYNC_TOPIC, topics = SYNC_TOPIC, groupId = "${spring.application.name}")
    public void listen(ConsumerRecord record, Acknowledgment acknowledgment) {
        try {
//            if (!synchronizable) return;

            var polSumId = Long.parseLong((String) record.value());
            syncTrip(polSumId);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        acknowledgment.acknowledge();
    }

    private void syncTrip(long polSumId) {
        log.info("Synchronize polSumId {} to delivery service", polSumId);
        var polAsum = polASumRepo.findOneByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found polAsum with polId " + polSumId));
        var delivery = polBeDeliveryRepo.findFirstByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found polBeDelivery with polId " + polSumId));
        var places = polBeDeliveryPlaceRepo.findAllByPolSumId(polSumId);
        var imageMap = polBeDeliveryImageRepo.findAllByPolSumId(polSumId)
                .stream()
                .filter(i -> i.getPlaceId() != null)
                .collect(Collectors.groupingBy(PolBeDeliveryImage::getPlaceId, Collectors.mapping(PolBeDeliveryImage::getDeliveryImageUrl, Collectors.toList())));

        var deliverTripDto = new DeliveryTripDto();
        deliverTripDto.setBookingID(delivery.getBookingId());
        deliverTripDto.setCustomerName(polAsum.getBuyerName());
        deliverTripDto.setCustomerPhone(polAsum.getBuyerPhone());
        deliverTripDto.setCustomerEmail(polAsum.getBuyerEmail());
        deliverTripDto.setVehicleNumber(delivery.getVehicleNumber());
        deliverTripDto.setStartTime(DateTimeUtil.toString(polAsum.getEffectiveDate(), DATE_PATTERN));
        deliverTripDto.setEndTime(Optional.ofNullable(delivery.getPolEndTime()).map(v -> DateTimeUtil.toString(v, DATE_PATTERN)).orElse(null));
        deliverTripDto.setEstimatedEndTime(DateTimeUtil.toString(polAsum.getExpireDate(), DATE_PATTERN));

        var orgPlaceDto = new DeliveryTripDto.DeliveryOriginalPlaceDto();
        orgPlaceDto.setId(delivery.getStartPlaceId());
        orgPlaceDto.setName(delivery.getStartPlaceName());
        orgPlaceDto.setImages(imageMap.get(orgPlaceDto.getId()));
        deliverTripDto.setOriginPlace(orgPlaceDto);

        deliverTripDto.setDestinationPlaces(places.stream().filter(p -> !p.getPlaceId().equals(orgPlaceDto.getId()))
                .map(p -> {
                    var dstPlaceDto = new DeliveryTripDto.DeliveryDestinationPlaceDto();
                    dstPlaceDto.setId(p.getPlaceId());
                    dstPlaceDto.setName(p.getPlaceName());
                    dstPlaceDto.setReason(p.getNote());
                    dstPlaceDto.setStatus(p.getStatus());
                    dstPlaceDto.setDistance(p.getDistance());
                    dstPlaceDto.setInsuranceFee(p.getInsuranceFee());
                    dstPlaceDto.setImages(imageMap.get(p.getPlaceId()));

                    return dstPlaceDto;
                })
                .toList()
        );

        deliverTripDto.setTotalDistance(delivery.getTotalDistance());
        deliverTripDto.setTotalInsuranceFee(delivery.getTotalInsuranceFee());
        deliverTripDto.setStatus(delivery.getPolTripStatus());
        deliverTripDto.setCityId(delivery.getCityId());

        deliverTripDto.setPolAmount(polAsum.getAmount());
        deliverTripDto.setPolCertCode(polAsum.getCertCode());
        deliverTripDto.setMacCode(delivery.getPolMacCode());
        deliverTripDto.setOpesFee(polAsum.getTotalFee());
        deliverTripDto.setOpesPolNo(polAsum.getPolNo());

        httpClientService.callPostJson(apiDomain + "/inter/delivery/booking/sync",
                deliverTripDto,
                Object.class);
    }

    private void sendTripToSyncQueue(Long polSumId) {
        kafkaTemplate.send(SYNC_TOPIC, String.valueOf(polSumId));
    }

    @Transactional
    public void putTripToSyncQueue(LocalDate from, LocalDate to) {
        polBeDeliveryRepo.findPolSumIdInStartTimeRange(from.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant(),
                        to.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant()
                )
                .forEach(this::sendTripToSyncQueue);
    }
}
