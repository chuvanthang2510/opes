package vn.com.opes.invoices.cache;


import org.redisson.api.RMapCache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class CacheConfig extends CacheBase{
    private RMapCache<String, Map<String, String>> configCacheLogHistory;
    @Override
    public CacheGroup getGroup() {
        return CacheGroup.CacheConfig;
    }

    @Override
    protected RMapCache<String, Map<String, String>> getCacheLogHistory() {
        return configCacheLogHistory;
    }


    private RMapCache<String,Boolean> configsEnable;

    @PostConstruct
    public void innit() {
        this.configsEnable = cacheHelper.getRMapCache(getGroup().getValue(), CACHE_PREFIX + ":configsEnable");
    }

    // [true] enable import and publish invoice via VPNT, if [false] then only import invoice into vpnt portal
//    private final String enableAutoExport = "enableAutoExport";
//    public boolean enableAutoExport(){
//        if (configsEnable.containsKey(enableAutoExport)){
//            return configsEnable.get(enableAutoExport);
//        }
//        return false;
//    }

//    public void setEnableAutoExport(Boolean value){
//        configsEnable.put(enableAutoExport,value);
//    }

    @Value("${invoices.pilot:false}")
    private Boolean invoicePilotMode;
    private final String enablePilotMode = "enablePilotMode";
    public boolean enablePilotMode(){
        if (configsEnable.containsKey(enablePilotMode)){
            return configsEnable.get(enablePilotMode);
        }
        else{
            setEnablePilotMode(invoicePilotMode);
        }
        return invoicePilotMode;
    }
    public void setEnablePilotMode(Boolean value){
        configsEnable.put(enablePilotMode,value);
    }

    // [true] allow export invoice function, [false] stop export function, but request is saved
    private final String enableAllowedExportInvoice = "enableAllowedExportInvoice";
    public boolean enableAllowedExportInvoice(){
        if (configsEnable.containsKey(enableAllowedExportInvoice)){
            return configsEnable.get(enableAllowedExportInvoice);
        }
        else{
            setEnableAllowedExportInvoice(true);
        }
        return true;
    }

    public void setEnableAllowedExportInvoice(Boolean value){
        configsEnable.put(enableAllowedExportInvoice,value);
    }

    public Map<String,Boolean> getAllCheckConfig(){
        return configsEnable.readAllMap();
    }


    // [true] allow run job invoice, [false] stop job invoice
    private final String enableRunJobInvoice = "enableRunJobInvoice";
    public boolean enableRunJobInvoice(){
        if (configsEnable.containsKey(enableRunJobInvoice)){
            return configsEnable.get(enableRunJobInvoice);
        }
        return true;
    }

    public void setEnableRunJobInvoice(Boolean value){
        configsEnable.put(enableRunJobInvoice,value);
    }


    // [true] allow run job invoice send email to customer, [false] stop job invoice send email
    private final String enableRunJobInvoiceSendEmail = "enableRunJobInvoiceSendEmail";
    public boolean enableRunJobInvoiceSendEmail(){
        if (configsEnable.containsKey(enableRunJobInvoiceSendEmail)){
            return configsEnable.get(enableRunJobInvoiceSendEmail);
        }
        return true;
    }

    public void setEnableRunJobInvoiceSendEmail(Boolean value){
        configsEnable.put(enableRunJobInvoiceSendEmail,value);
    }


    // [true] allow run job invoice in urgent mode, [false] run normally
    private final String enableRunJobInUrgentMode = "enableRunJobInUrgentMode";
    public boolean enableRunJobInUrgentMode(){
        if (configsEnable.containsKey(enableRunJobInUrgentMode)){
            return configsEnable.get(enableRunJobInUrgentMode);
        }
        return false;
    }

    public void setEnableRunJobInUrgentMode(Long timeToLiveInHours){
        configsEnable.put(enableRunJobInUrgentMode,true, timeToLiveInHours, TimeUnit.HOURS);
    }
    public void setDisableRunJobInUrgentMode(){
        configsEnable.remove(enableRunJobInUrgentMode);
    }



    // [true] allow run job invoice in urgent mode, [false] run normally
    private final String turnOnAlamMode = "turnOnAlamMode";
    public boolean turnOnAlamMode(){
        if (configsEnable.containsKey(turnOnAlamMode)){
            return configsEnable.get(turnOnAlamMode);
        }
        return false;
    }

    public void setEnableTurnOnAlamMode(Long timeToLiveInHours){
        configsEnable.put(turnOnAlamMode,true, timeToLiveInHours, TimeUnit.HOURS);
    }
    public void setDisableTurnOnAlamMode(){
        configsEnable.remove(turnOnAlamMode);
    }


//    // [true] allow run job to check dbwaiting table to export invoice, [false] stop job
//    private final String enableRunJobDBWaiting = "enableRunJobDBWaiting";
//    public boolean enableRunJobDBWaiting(){
//        if (configsEnable.containsKey(enableRunJobDBWaiting)){
//            return configsEnable.get(enableRunJobDBWaiting);
//        }
//        return true;
//    }
//
//    public void setEnableRunJobDBWaiting(Boolean value){
//        configsEnable.put(enableRunJobDBWaiting,value);
//    }



    // [true] allow run job to check dbwaiting table to export invoice, [false] stop job
    private final String enableRunJobCheckCQTAndDownFile = "enableRunJobCheckCQTAndDownFile";
    public boolean enableRunJobCheckCQTAndDownFile(){
        if (configsEnable.containsKey(enableRunJobCheckCQTAndDownFile)){
            return configsEnable.get(enableRunJobCheckCQTAndDownFile);
        }
        return true;
    }

    public void setEnableRunJobCheckCQTAndDownFile(Boolean value){
        configsEnable.put(enableRunJobCheckCQTAndDownFile,value);
    }


//    private final String enableRunJobDbProdSummary = "enableRunJobDbProdSummary";
//    public boolean enableRunJobTotalProductDoesNotRequireInvoice() {
//        if (configsEnable.containsKey(enableRunJobDbProdSummary)) {
//            return configsEnable.get(enableRunJobDbProdSummary);
//        }
//        return true;
//    }
//
//    public void setEnableRunJobDbProdSummary(Boolean value) {
//        configsEnable.put(enableRunJobDbProdSummary, value);
//    }


}
