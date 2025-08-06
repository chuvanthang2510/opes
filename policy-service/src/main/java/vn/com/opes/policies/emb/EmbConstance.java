package vn.com.opes.policies.emb;


import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class EmbConstance {

    @Getter
    public final class BenUnit{
        private final String FIX = "FIX";
        private final String FIX_DAY = "FIX_DAY";
        private final String FIX_MONTH = "FIX_MONTH";
        private final String PERCENT_AMOUNT = "PERCENT_AMOUNT";
        private final String FLEX_MONTH = "FLEX_MONTH";
    }

    @Getter
    public final class ProgCode{
        private final String OPES_CAR = "PROG_OPES_CAR";
    }

    @Getter
    private final BenUnit benUnit = new BenUnit();

    @Getter
    private final ProgCode progCodes = new ProgCode();


    @Getter
    private final String serviceName = "policies-service";


    @Getter
    private final String jsonKeyGoodCode = "goodCode";

    @Getter
    private final String jsonKeyPolActive = "polActive";

    @Getter
    private final String jsonKeyPkgCode = "pkgCode";
    @Getter
    private final String jsonKeyPolNo = "polNo";

    @Getter
    private final String jsonKeySumInsurance = "sumInsurance";

    @Getter
    private final String elementKeyPolicies = "$policies";

    @Getter
    private final String outputKeyVpbTpl = "output-vpb-tpl";

    @Getter
    private final String outputKeyPolBase = "output-pol-base";

    @Getter
    private final String viewNamePolBack = "pol-back";


    @Getter
    private final String chnNameMAFC = "MAFC";

    @Getter
    private final String apiCodeMafcCfeV3 = "mafc-cfe-v3";

    @Getter
    private final String apiCodeMafcPa = "mafc-pa";

    @Getter
    private final String jsonKeyPolCoverage = "polCoverage";

    @Getter
    private final String jsonKeyPolPackages = "polPackages";

    // CAR
    @Getter
    private final String jsonKeyOpesCoverages = "opesCoverages";

    @Getter
    private final String jsonKeyTotalCoreCovers = "totalCoreCovers";

    @Getter
    private final String jsonKeyDurations = "durations";

    @Getter
    private final String jsonKeyDuration = "duration";

    @Getter
    private final String RULE_VALUE_OCAR_BASE_COV = "OCAR_BASE_COV";

    @Getter
    private final String jsonKeyOverLimitSumInsurance = "overLimitSumInsurance";

    @Getter
    private final String jsonKeyPassLimitSumInsurance = "passLimitSumInsurance";

    @Getter
    private final String jsonKeyOrderStatus = "orderStatus";

    @Getter
    private final String COV_TYPE_CAR_BASE = "CAR_BASE";

    @Getter
    private final String COV_TYPE_CAR_ADD_ON = "CAR_ADD_ON";


    @Getter
    private final String DURATION_MONTH = "MONTH";

    @Getter
    private final String DURATION_DAY = "DAY";

}
