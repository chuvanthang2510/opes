package vn.com.opes.integration.coinsurance;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.coinsurance.mic.CoinsuranceMICService;
import vn.com.opes.integration.coinsurance.pjico.CoinsurancePJICOService;
import vn.com.opes.policies.dao.enums.CoinsuranceVendor;
import vn.com.opes.policies.dao.repos.PolCoInsuranceRepo;
import vn.com.opes.policies.rest.payload.coinsurance.CoinsuranceOrgDto;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class CoinsuranceService {
    @Autowired
    private final CoinsuranceMICService coinsuranceMICService;

    @Autowired
    private final CoinsurancePJICOService coinsurancePJICOService;

    @Autowired
    private final PolCoInsuranceRepo polCoInsuranceRepo;

    @Autowired
    MonitoringServices monitoringServices;

    public String getSaleEmailByPolSumId(Long polSumId, String partner) {
        var polCoInsuranceOptional = polCoInsuranceRepo.findByPolSumId(polSumId);

        if (polCoInsuranceOptional.isPresent()) {
            var polCoInsurance = polCoInsuranceOptional.get();
            var coCode = polCoInsurance.getCoInsuranceCode();
            if (Objects.equals(coCode, partner) || partner == null) {
                CoinsuranceOrgDto value = null;
                try {
                    if (Objects.equals(coCode, CoinsuranceVendor.CO_INS_MIC)) {
                        value = coinsuranceMICService.getSaleEmail(polSumId);
                    }

                    if (Objects.equals(coCode, CoinsuranceVendor.CO_INS_PJICO)) {
                        value = coinsurancePJICOService.getSaleEmail(polSumId);
                    }

                    if (value != null && value.getSaleEmail() != null) {
                        return value.getSaleEmail();
                    }
                } catch (Exception e) {
                    log.error(e.toString());
                    monitoringServices.sendError("Can not get CO-INSURANCE officer email", e.toString());
                }
            }
        }
        return null;
    }
}
