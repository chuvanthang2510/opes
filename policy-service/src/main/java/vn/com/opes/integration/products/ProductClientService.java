package vn.com.opes.integration.products;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.products.dto.OrderPricingDto;
import vn.com.opes.integration.products.dto.OrderPricingPkgDto;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;
import vn.com.opes.policies.dao.cache.program.ProgPackagesCache;
import vn.com.opes.policies.dao.dto.pols.PolASumDto;
import vn.com.opes.policies.dao.dto.pols.PolXCarDto;
import vn.com.opes.policies.dao.repos.PolXccarDriverV1Repo;
import vn.com.opes.policies.dao.repos.ProgCoveragesRepo;
import vn.com.opes.policies.emb.EmbConstance;
import vn.com.opes.policies.emb.refs.ObjDateTime;

import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;


@Slf4j
@Service
public class ProductClientService {
    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private MonitoringServices monitoringServices;
    @Autowired
    private ProductProperties productProperties;
    @Autowired
    private ProgPackagesCache packagesCache;
    @Autowired
    private ProgCoveragesRepo progCoveragesRepo;
    @Autowired
    private EmbConstance embConstance;

    @Autowired
    private ObjectMapper objectMapper;


    @Autowired
    private PolXccarDriverV1Repo polXccarDriverV1Repo;

    public OpesResponseDto<OrderPricingDto> getCarEstPricePackage(String channel, String progCode, String version, String specCat, Double pricingDiscountRate, Map<String, Object> request) {
        try {
            log.info(new ObjectMapper().writeValueAsString(request));
            var api = String.format("%s%s/%s/%s/%s/%s", productProperties.getHostBase(), productProperties.getOrderCarPremium(), channel, progCode, version, specCat);
            log.info("pricingDiscountRate: {}", pricingDiscountRate);
            return opesRestService.callPostJson(new HashMap<>() {{
                put("pricingDiscountRate", pricingDiscountRate);
            }}, api, request, new ParameterizedTypeReference<>() {
            });
        } catch (Exception ex) {
            log.error("getOrderSpec exception", ex);
            return OpesResponseDto.of(OpesStatusCode.NOT_READABLE, ex.getMessage());
        }
    }

    public void addMissingFieldsForCalculatePremiumChangedCar(Map<String, Object> newRequest, Long polSumId) {
        var driver = polXccarDriverV1Repo.findActiveDriverByPolSumId(polSumId);
        if (driver.isPresent()) {
            var driverBirthdayKey = "driverBirthday";
            var driverExperienceKey = "driverExperience";

            var birthDay = ObjDateTime.of(driver.get().getDriverBirthday());
            var strDate = birthDay.toString("dd-MM-yyyy");
            newRequest.put(driverBirthdayKey, strDate);

            var driverExperience = Year.now().getValue() - driver.get().getDriverYear();
            newRequest.put(driverExperienceKey, driverExperience);
        }
    }

    public OpesResponseDto<OrderPricingPkgDto> updateCarPricingRequest(PolASumDto originPol, PolXCarDto originXCarDto, Map<String, Object> newRequest, boolean isEndorsement) {
        var response = new OpesResponseDto<OrderPricingPkgDto>();
        newRequest.remove("covComponents");
        newRequest.remove("opesCoverages");
        newRequest.remove("underInsuranceWaiver");
        newRequest.remove("finalRate");
        newRequest.remove("maxRate");
        newRequest.remove("minRate");

        if(isEndorsement) {
            var vehicleAge = ObjDateTime.of(originPol.getInsertTime()).getYear() - Long.valueOf(newRequest.get("vehicleYear").toString());
            newRequest.put("vehicleYear", vehicleAge);
        }

        var pricingResponse = getCarEstPricePackage(originPol.getPolChannel(), originPol.getPolProgCode(), originXCarDto.getPricingVersion(), originXCarDto.getPricingConfig(), 0D, newRequest);
        if (pricingResponse.isSuccess() && pricingResponse.getContent() != null) {
            var price = pricingResponse.getContent();
            if (price.getPackages() != null && !price.getPackages().isEmpty()) {
                var pkgCode = newRequest.containsKey("polPkgCode")
                        ? newRequest.get("polPkgCode")
                        : newRequest.containsKey("pkgCode")
                            ? newRequest.get("pkgCode")
                            : originPol.getPolPkgCode();
                var selectedPkg = price.getPackages().get(pkgCode);
                if (selectedPkg != null) {
                    newRequest.put("finalRate", selectedPkg.getFinalRate());
                    newRequest.put("maxRate", selectedPkg.getMaxRate());
                    newRequest.put("minRate", selectedPkg.getMinRate());

                    // COVERAGES
                    var covComponents = new ArrayList<Map<String, Object>>();
                    selectedPkg.getBaseCovComponents().forEach((k, v) -> {
                        covComponents.add(new HashMap<>() {{
                            put("rawCode", k);
                            put("covFee", v);
                        }});
                    });
                    newRequest.put("covComponents", covComponents);
                    var coverageUpdate = new ArrayList<Map<String, Object>>();
                    var coverageList = new HashMap<String, Map<String, Object>>();

                    AtomicLong underInsuranceWaiver = new AtomicLong(0);
                    selectedPkg.getCoverages().forEach((k, v) -> {
                        long covValue = 0;
                        if (selectedPkg.getDefaultCovAddOn04() != null
                                && !selectedPkg.getDefaultCovAddOn04().isEmpty()
                                && selectedPkg.getDefaultCovAddOn04().containsKey(k)) {
                            covValue = selectedPkg.getDefaultCovAddOn04().get(k);
                            underInsuranceWaiver.addAndGet(covValue);
                        }

                        Double vatCov = v.getTotalPremium() / 1.1;
                        long finalCovValue = covValue;

                        coverageList.put(k, new HashMap<>() {{
                            put("totalPremium", v.getTotalPremium());
                            put("premium", vatCov.longValue());
                            put("covValue", finalCovValue);
                        }});
                        coverageUpdate.add(new HashMap<>() {{
                            put("totalPremium", v.getTotalPremium());
                            put("premium", vatCov.longValue());
                            put("covValue", finalCovValue);
                            put("covCode", k);
                        }});
                    });

                    //Base coverage
                    var packageResult = packagesCache.getPacksByProgCode(originPol.getPolProgCode());
                    var covCodes = packageResult.get(pkgCode);
                    var allCoverages = progCoveragesRepo.findAllByCovCodeInOrderByCovSortOrderNo(covCodes);
                    var optionalFoundBaseCov = allCoverages.stream().filter(coverage -> embConstance.getCOV_TYPE_CAR_BASE().equals(coverage.getCovType())).findAny();

                    if (optionalFoundBaseCov.isPresent()) {
                        var foundBaseCov = optionalFoundBaseCov.get();
                        coverageList.put(foundBaseCov.getCovCode(), new HashMap<>() {{
                            put("totalPremium", selectedPkg.getTotalCorePremium());
                            put("premium", Math.round(selectedPkg.getTotalCorePremium() / 1.1));
                            put("covValue", 0);
                        }});
                        coverageUpdate.add(new HashMap<>() {{
                            put("totalPremium", selectedPkg.getTotalCorePremium());
                            put("premium", Math.round(selectedPkg.getTotalCorePremium() / 1.1));
                            put("covValue", 0);
                            put("covCode", foundBaseCov.getCovCode());
                        }});
                    }

                    newRequest.put("underInsuranceWaiver", underInsuranceWaiver.get());
                    newRequest.put("opesCoverages", coverageList);
                    newRequest.put("polCoverages", coverageUpdate);

                    response.setContent(selectedPkg);
                } else {
                    response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
                    response.setMessage("pkg: " + originPol.getPolPkgCode() + " NOT FOUND");
                }
            } else {
                try {
                    monitoringServices.sendError("ERROR: calculate fee error",
                            String.format(
                                    "<div><p>Channel: %s</p> <p>PolProgCode: %s</p> <p>PricingVersion: %s</p> <p>PricingConfig: %s</p> <p>PricingDiscountRate: %s</p> <pre style='white-space: pre-wrap;'>%s</pre> </hr> <p>Response::: %s</p> </div>",
                                    originPol.getPolChannel(), originPol.getPolProgCode(), originXCarDto.getPricingVersion(), originXCarDto.getPricingConfig(), 0D, objectMapper.writeValueAsString(newRequest), objectMapper.writeValueAsString(pricingResponse.getContent()))
                    );
                } catch (JsonProcessingException e) {
                    throw new RuntimeException(e);
                }
                if (price.getMissingFields() != null) {
                    var sb = new StringBuilder();
                    price.getMissingFields().forEach((k, v) -> {
                        sb.append(k).append(": ").append(v);
                    });
                    response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
                    response.setMessage(sb.toString());
                } else {
                    response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
                    response.setMessage(pricingResponse.getMessage());
                }
            }
            return response;
        }

        response.setResponseConde(OpesStatusCode.NOT_READABLE);
        response.setMessage(response.getMessage());
        return response;
    }

}
