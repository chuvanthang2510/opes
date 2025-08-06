package vn.com.opes.invoices.cache;


import lombok.Getter;
import org.redisson.api.RMapCache;
import org.redisson.api.RSetCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.com.opes.invoices.dao.repos.InvoicePolConfigRepo;
import vn.com.opes.invoices.dto.ProgramDetailDto;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Component
public class CacheInvoices extends CacheBase{

    @Autowired
    private InvoicePolConfigRepo invoicePolConfigRepo;

    private RMapCache<String, Map<String, String>> couponsCacheLogHistory;
    @Override
    public CacheGroup getGroup() {
        return CacheGroup.CacheInvoices;
    }

    @Override
    protected RMapCache<String, Map<String, String>> getCacheLogHistory() {
        return couponsCacheLogHistory;
    }


    @Getter
    private RSetCache<Long> requestIdsCheckCQTExport;
    @Getter
    private RSetCache<Long> requestIdsCheckCQTInProcessing;


    @Getter
    private RSetCache<Long> requestIdsDownloadPdfFileExport;
    @Getter
    private RSetCache<Long> requestIdsDownloadPdfFileInProcessing;


    @Getter
    private RSetCache<Long> requestIdsWaitingExport;
    @Getter
    private RSetCache<Long> requestIdsWaitingExportInProcessing;

    @Getter
    private RSetCache<Long> requestIdsWaitingGovInProcessing;

    @Getter
    private RSetCache<Long> requestIdsWaitingEmail;
    @Getter
    private RSetCache<Long> requestIdsWaitingEmailInProcessing;


    private RMapCache<String, Boolean> simpleLockCheck;


    // progCode -- progObject
    private RMapCache<String, ProgramDetailDto> programConfigs;



    @PostConstruct
    public void innit() {
        this.requestIdsCheckCQTExport = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsCheckCQTExport");
        this.requestIdsCheckCQTInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsCheckCQTInProcessing");

        this.requestIdsDownloadPdfFileExport = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsDownloadPdfFileExport");
        this.requestIdsDownloadPdfFileInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsDownloadPdfFileInProcessing");

        this.requestIdsWaitingExport = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsWaitingExport");
        this.requestIdsWaitingExportInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsWaitingExportInProcessing");
        this.requestIdsWaitingGovInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsWaitingGovInProcessing");
        this.requestIdsWaitingEmail = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsWaitingEmail");
        this.requestIdsWaitingEmailInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":requestIdsWaitingEmailInProcessing");
        this.simpleLockCheck = cacheHelper.getRMapCache(getGroup().getValue(),CACHE_PREFIX + ":simpleLockCheck");
        this.programConfigs = cacheHelper.getRMapCache(getGroup().getValue(),CACHE_PREFIX + ":programConfigs");
    }

    public void releaseResourceKey(String resourceKey){
        simpleLockCheck.remove(resourceKey);
    }
    public boolean lockUniqueOfResource(String resourceKey, long ttlInSec){
        if (!simpleLockCheck.containsKey(resourceKey)){
            simpleLockCheck.put(resourceKey,true, ttlInSec, TimeUnit.SECONDS);
            return true;
        }

        return false;
    }



    public ProgramDetailDto getProgByProgCode(String code){
        if (programConfigs.isEmpty()){
            reloadProgramConfig();
        }

        return programConfigs.get(code);
    }

    public List<ProgramDetailDto> getAllProgConfigs(){
        if (programConfigs.isEmpty()){
            reloadProgramConfig();
        }
        return new ArrayList<>(programConfigs.values());
    }

    public Optional<ProgramDetailDto> findOneByProgCode(String code){
        var obj = getProgByProgCode(code);
        if (obj != null){
            return Optional.of(obj);
        }
        return Optional.empty();
    }

    public void reloadProgramConfig(){
        programConfigs.putAll(
                invoicePolConfigRepo.findAll()
                        .stream().map(ProgramDetailDto::new)
                        .collect(Collectors.toMap(ProgramDetailDto::getProgCode, v -> v))
        );
    }

//    public boolean allowExportInvoice(String code){
//        var check = findOneByProgCode(code);
//        return check.map(ProgramDetailDto::isAllowExport).orElse(false);
//    }

}
