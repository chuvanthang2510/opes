package vn.com.opes.policies.emb;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.docengine.DocEngineProperties;
import vn.com.opes.integration.flightdata.service.FlightDataService;
import vn.com.opes.integration.storage.StorageClientService;
import vn.com.opes.integration.utils.RandomUtil;
import vn.com.opes.policies.com.ConvertComponent;
import vn.com.opes.policies.dao.cache.config.*;
import vn.com.opes.policies.dao.cache.flights.FlightDataCache;
import vn.com.opes.policies.dao.cache.program.ProgBenefitsCache;
import vn.com.opes.policies.dao.cache.program.ProgConfigCache;
import vn.com.opes.policies.dao.cache.program.ProgCoveragesCache;
import vn.com.opes.policies.dao.cache.program.ProgPackagesCache;
import vn.com.opes.policies.dao.cache.sales.SaleDataCache;
import vn.com.opes.policies.dao.cache.shames.ProgramSchemaCache;
import vn.com.opes.policies.dao.donamic.PkgPolicyFunc;
import vn.com.opes.policies.dao.dto.cache.config.ConfigAdjustFeeDto;
import vn.com.opes.policies.dao.dto.cache.config.ConfigParamDto;
import vn.com.opes.policies.dao.dto.cache.program.ProgApiFuncDto;
import vn.com.opes.policies.dao.dto.cache.program.ProgCoverageDto;
import vn.com.opes.policies.dao.enums.BusinessFunc;
import vn.com.opes.policies.dao.errors.ErrorsHandler;
import vn.com.opes.policies.emb.cache.EmbeddedCache;
import vn.com.opes.policies.emb.funcs.AbstractFunc;
import vn.com.opes.policies.kame.cmd.pols.OdinPolicyCommand;
import vn.com.opes.properties.VpBankKeyProperties;

import java.util.*;

@Slf4j
@Component
public class EmbInstance {

    @Autowired
    private FuncFactory funcFactory;
//    public FuncFactory funcFactory(){return funcFactory;}
    public AbstractFunc createFunc(String funcTemplate){
        return funcFactory.createFunc(funcTemplate);
    }

    @Autowired
    private ErrorsHandler errorsHandler;
    public ErrorsHandler errorHandler(){return errorsHandler;}

    @Autowired
    private TracesLogging tracesLogging;
    public TracesLogging tracesLogging() {return tracesLogging;}

    @Autowired
    private DocEngineProperties docEngineProperties;

    @Autowired
    private PkgPolicyFunc pkgPolicyFunc;
    public PkgPolicyFunc pkgPolicyFunc(){return pkgPolicyFunc;}

    @Autowired
    private ConfigCoInsuranceCache configCoInsuranceCache;
    public ConfigCoInsuranceCache configCoInsuranceCache(){return configCoInsuranceCache;}

    // TODO: wiil remove this in the future!
    @Autowired
    private VpBankKeyProperties vpBankKeyProperties;
    public VpBankKeyProperties vpBankKeyProperties(){return vpBankKeyProperties;}


    @Autowired
    private EmbeddedCache cache;
    public EmbeddedCache cache(){return cache;}

    @Autowired
    private ProgCoveragesCache coveragesCache;
    public ProgCoveragesCache coveragesCache() {
        return coveragesCache;
    }

    @Autowired
    private ProgBenefitsCache progBenefitsCache;
    public ProgBenefitsCache progBenefitsCache() {
        return progBenefitsCache;
    }

    @Autowired
    private ProgPackagesCache packagesCache;
    public ProgPackagesCache packagesCache(){
        return packagesCache;
    }

    @Autowired
    private ProgConfigCache progConfigCache;
    public ProgConfigCache progConfigCache(){return progConfigCache;}

    @Autowired
    private ProgramSchemaCache programSchemaCache;
    public ProgramSchemaCache policySchemaCache(){return programSchemaCache;}

    @Autowired
    private ConfigAdjustFeeCache adjustFeeCache;

    @Autowired
    private ConfigCParamsCache configCParamsCache;

    @Autowired
    private ConfigTransformCache configTransformCache;

    @Autowired
    private StorageClientService storageClientService;
    public StorageClientService storageClientService(){return storageClientService;}


    @Autowired
    private FlightDataService flightDataService;
    public FlightDataService flightDataService(){return flightDataService;}


    @Autowired
    private SaleDataCache saleDataCache;
    public SaleDataCache saleDataCache(){return saleDataCache;}

    @Autowired
    private ProgPackagesCache progPackagesCache;

    @Autowired
    private ProgCoveragesCache progCoveragesCache;

    @Autowired
    private FlightDataCache flightDataCache;

    @Autowired
    private ConfigFieldNameCache configFieldNameCache;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private ConfigHolidaysCache configHolidaysCache;


    public Date getDateAfterHolidays(Date date) {
        Date newDate = date;
        Calendar c1 = Calendar.getInstance();
        c1.setTime(newDate);
        while (
                (c1.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || c1.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) ||
                        configHolidaysCache.getHolidayByDay(c1.getTime()) != null
        ) {
            c1.add(Calendar.DATE, 1);
        }
        return c1.getTime();

    }


    public List<ProgCoverageDto> getListCoverages(List<String> covCodes) {
        try {
            return progCoveragesCache.getListCovCodes(covCodes);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            monitoringServices.sendError("getListCoverages",List.of(covCodes), e);
            return List.of();
        }
    }

    public List<ProgCoverageDto> getListCoverages(String prodCode, String pkgCode){
        try {
            return progCoveragesCache.getListCovCodes(progPackagesCache.listCovCodes(prodCode,pkgCode));
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            monitoringServices.sendError("getListCoverages",List.of(prodCode, pkgCode), e);
            return null;
        }
    }
    public boolean cParamsContain(String jsonKey,String value){
        List<ConfigParamDto> list = configCParamsCache.getAllCParams(null).get(jsonKey);
        return list.stream().anyMatch(e -> e.getValue().equals(value));
    }

    public Optional<ConfigParamDto> _cParamsObj(String jsonKey, String value){
        List<ConfigParamDto> list = configCParamsCache.getAllCParams(null).get(jsonKey);
        return list != null ? list.stream().filter(e -> e.getValue().equals(value)).findFirst() : Optional.empty();
    }

    public Map<String,String> transformByCode(String progCode, String transCode){
        return configTransformCache.getFromMapTo(progCode,transCode);
    }

    public ConfigAdjustFeeDto adjustFee(String progCode, String name) {
        return adjustFeeCache.getAdjustmentFee(progCode, name);
    }

    public ConfigParamDto cParamsObj(String jsonKey, String value) {
        Optional<ConfigParamDto> cParamsObj = _cParamsObj(jsonKey, value);
        return cParamsObj.orElse(null);
    }

    public String getFieldDisplayName(String groupKey, String fieldKey) {
        var allFieldName = configFieldNameCache.getAllFieldName();
        var list = allFieldName.get(ConvertComponent.snackToCamelCase(groupKey));

        if (!list.isEmpty()) {
            var foundItem = list.stream().filter(e -> e.getFieldName().equalsIgnoreCase(ConvertComponent.snackToCamelCase(fieldKey))).findFirst();
            if (foundItem.isPresent()) {
                return foundItem.get().getDisplayName();
            }
        }
        return "";
    }

    public String getStringRefObj(String refObj, Object value) {
        if (refObj.startsWith("$FIELDNAME")) {
            String groupKey = refObj.split("\\.")[1];
            String fieldKey = value.toString().split("\\.")[1];
            return getFieldDisplayName(groupKey, fieldKey + "");
        }
        if (refObj.startsWith("$NCPARAMS_DEFAULT_VALUE")) {
            String jsonKey = refObj.split("\\.")[1];
            ConfigParamDto cParamsObj = cParamsObj(jsonKey, value + "");
            if (cParamsObj != null) {
                return cParamsObj.getName();
            }
            cParamsObj = cParamsObj(jsonKey, "DEFAULT_VALUE");
            if (cParamsObj != null) {
                return cParamsObj.getName();
            }
            return "not-found: DEFAULT_VALUE or value: " + value;
        }
        else if (refObj.startsWith("$NCPARAMS")) {
            String jsonKey = refObj.split("\\.")[1];
            ConfigParamDto cParamsObj = cParamsObj(jsonKey, value + "");
            if (cParamsObj != null) {
                return cParamsObj.getName();
            }
            return "not-found: " + value;
        }
        else if (refObj.startsWith("$COINS")) {
            var temp = refObj.split("\\.");
            String jsonKey = temp[1];
            var coIns = configCoInsuranceCache().getCoInsuranceByCode(value.toString());
            if (coIns != null){
                var map = coIns.toJsonMap();
                if (map.containsKey(jsonKey)){
                    return map.get(jsonKey).toString();
                }
                return "not-found: "+value;
            }
            return "not-found: "+value;
        }
        else if (refObj.startsWith("$SALE")){
            // $SALE.organization.byId.name
            var temp = refObj.split("\\.");
            String jsonKey = temp[1];
            if (jsonKey.equals("organization")){
                var funcName = temp[2];
                if (funcName.equals("byId")){
                    var obj = saleDataCache().getOrganizationById(value.toString());
                    if (obj != null){
                        if (temp[3].equals("name")){
                            return obj.getName();
                        }
                        else if (temp[3].equals("address")){
                            return obj.getAddress();
                        }
                        return "not-found: "+value;
                    }
                    return "not-found: "+value;
                }
                return "not-found: "+value;
            }
            // $SALE.staff.byId.name
            // $SALE.staff.byId.email
            else if (jsonKey.equals("staff")){
                var funcName = temp[2];
                if (funcName.equals("byId")){
                    var obj = saleDataCache().getStaffById(value.toString());
                    if (obj != null){
                        if (temp[3].equals("name")){
                            return obj.getFullName();
                        }
                        else if (temp[3].equals("email")){
                            return obj.getEmail();
                        }
                        else if (temp[3].equals("phone")){
                            return obj.getPhone();
                        }
                        return "not-found: "+value;
                    }
                    return "not-found: "+value;
                }
                return "not-found: "+value;
            }
            return "not-found: "+value;
        }
        else if (refObj.startsWith("$FLIGHT")){
            var temp = refObj.split("\\.");
            String jsonKey = temp[1];
            if (jsonKey.equals("airline")){
                var airline= flightDataCache.getAirlineByICAOCode(value+"");
                if (airline != null){
                    if (temp[2].equals("localName")){
                        return airline.getLocalName();
                    }
                    else if (temp[2].equals("name")){
                        return airline.getName();
                    }
                    else{
                        return "not-imp: "+refObj;
                    }
                }
                return "not-found: "+value;
            }
            else if (jsonKey.equals("airport")){
                var airport= flightDataCache.getAirportByICAOCode(value+"");
                if (airport != null){
                    if (temp[2].equals("localName")){
                        return airport.getLocalName();
                    }
                    else if (temp[2].equals("name")){
                        return airport.getName();
                    }
                    else{
                        return "not-imp: "+refObj;
                    }
                }
                return "not-found: "+value;
            }
        }
        return "not-imp: "+refObj;
    }

    public String channelByMacro(String channelMarco){
        return channelMarco;
    }

//    public boolean lockUniqueProcess(String progCode, String key, String value){
//        ShieldMapProc<String, Set<String>> proc = cache.lockUniqueOfProgCode(progCode);
////        proc.updateOnLockAsync((locked, queue, mapCache, processingCache)->{
//////            if (mapCache.containsKey())
////        });
//        return false;
//    }

    public String fileCodeAndUrl(String prefixCode){
        return RandomUtil.generateUrlCertificateCode(prefixCode).toLowerCase();
//        String url = docEngineProperties.getCertHostBase()+"/"+code;
//        return Pair.of(code,url);
    }

    public String paymentRefId(String groupCode){
        return groupCode +"."+RandomUtil.currentTimeString();
    }



    public String certUrlString(String fCode){
        if (StringUtils.hasText(fCode) && !fCode.startsWith("http")){
            return docEngineProperties.getCertHostBase()+"/"+fCode;
        }
        return fCode;
    }
    public String setupPolNumber(Long polSumId){
        return pkgPolicyFunc.exePkgSetupPolNumber(polSumId);
    }

    public String setupPolNumber(String polPrefix, String certPrefix){
        return pkgPolicyFunc.createPolicyNumber(polPrefix, certPrefix);
    }
}
