package vn.com.opes.integration.foodcare;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.policies.dao.enums.BusinessFunc;
import vn.com.opes.policies.dao.enums.EventSignal;
import vn.com.opes.policies.dao.repos.PolASumRepo;
import vn.com.opes.policies.dao.repos.PolBuyerRepo;
import vn.com.opes.policies.dao.repos.PolFooCareRepo;
import vn.com.opes.policies.dao.repos.PolInsuredRepo;
import vn.com.opes.policies.service.events.PolicyEventSignalConsumer;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FoodCareSynchronizer implements PolicyEventSignalConsumer {
    private static final String SYNC_TOPIC = "KAFKA_FOODCARE_SYNC_TOPIC";
    @Value("${begroup.foodcare.domain}")
    private String foodCareApiDomain;
    @Value("${begroup.foodcare.synchronizable}")
    private boolean synchronizable;

    private final HttpClientService httpClientService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final PolFooCareRepo polFooCareRepo;
    private final PolBuyerRepo polBuyerRepo;
    private final PolInsuredRepo polInsuredRepo;
    private final PolASumRepo polASumRepo;

    @Transactional
    public void putTripToSyncQueue(LocalDate from, LocalDate to) {
        polFooCareRepo.findPolSumIdInStartTimeRange(from.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant(),
                        to.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant()
                )
                .forEach(this::sendTripToSyncQueue);
    }

    public void sendTripToSyncQueue(Long polSumId) {
        kafkaTemplate.send(SYNC_TOPIC, String.valueOf(polSumId));
    }

    @KafkaListener(id = SYNC_TOPIC, topics = SYNC_TOPIC, groupId = "${spring.application.name}")
    public void listen(ConsumerRecord record, Acknowledgment acknowledgment) {
        try {
//            if (!synchronizable) return;

            var polSumId = Long.parseLong((String) record.value());
            syncFoodCareTrip(polSumId);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        acknowledgment.acknowledge();
    }

    private void syncFoodCareTrip(Long polSumId) {
        log.info("Synchronize polSumId {} to food-care service", polSumId);
        var polAsum = polASumRepo.findOneByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found polAsum with polId " + polSumId));
        var foodCare = polFooCareRepo.findFirstByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found foodCare with polId " + polSumId));
        var buyer = polBuyerRepo.findByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found buyer with polId " + polSumId));
        var insurer = polInsuredRepo.findFirstByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException("Not found insurer with polId " + polSumId));

        var payload = new FoodCareTripDto();

        payload.setEstimatedEndTime(Optional.ofNullable(polAsum.getExpireDate()).map(v -> DateTimeUtil.toString(v, "dd-MM-yyyy HH:mm:ss")).orElse(null));
        payload.setStartTime(Optional.ofNullable(polAsum.getEffectiveDate()).map(v -> DateTimeUtil.toString(v, "dd-MM-yyyy HH:mm:ss")).orElse(null));
        payload.setPolNo(polAsum.getPolNo());
        payload.setCertCode(polAsum.getCertCode());
        payload.setFee(polAsum.getFee());
        payload.setTotalFee(polAsum.getTotalFee());
        payload.setAmount(polAsum.getAmount());

        payload.setBuyerEmail(buyer.getBuyerEmail());
        payload.setBuyerName(buyer.getBuyerName());
        payload.setBuyerPhone(buyer.getBuyerPhone());

        payload.setReceiverPhone(insurer.getPhone());
        payload.setReceiverName(insurer.getName());

        payload.setDestinationPlace(foodCare.getPolEndPlace());
        payload.setOriginPlace(foodCare.getStartPlace());
        payload.setVehicleNumber(foodCare.getVehicleNumber());
        payload.setDistance(foodCare.getDistance());
        payload.setStatus(foodCare.getTripStatus());
        payload.setEndTime(Optional.ofNullable(foodCare.getEndTime()).map(v -> DateTimeUtil.toString(v, "dd-MM-yyyy HH:mm:ss")).orElse(null));
        payload.setZoneGroup(foodCare.getZoneGroup());
        payload.setSendAsGift(foodCare.getSendAdGift() != null && foodCare.getSendAdGift() ? 1 : 0);
        payload.setBookingID(foodCare.getBookingId());
        payload.setExpireTimeCv1(foodCare.getPolExpireCv1());
        payload.setExpireTimeCv2(foodCare.getPolExpireCv2());

        httpClientService.callPostJson(foodCareApiDomain + "/inter/foodcare/booking/sync",
                payload,
                Object.class);
    }

    @Override
    public void issueEvent(String progCode, String funcName, EventSignal signal, Long polSumId, Long changeId) {
        if (!synchronizable) return;

        if ("PROG_BE_FOODCARE".equals(progCode)
                && (("CREATE".equals(funcName) && signal == EventSignal.ACTIVE_POLICY)
                || ("BE_ENDTRIP_UPDATE".equals(funcName) && signal == EventSignal.APPLY_CHANGE_POLICY))) {
            sendTripToSyncQueue(polSumId);
        }
    }
}
