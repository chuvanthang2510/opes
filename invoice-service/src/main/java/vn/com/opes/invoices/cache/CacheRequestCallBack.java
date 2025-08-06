package vn.com.opes.invoices.cache;

import lombok.Getter;
import org.redisson.api.RMapCache;
import org.redisson.api.RSetCache;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Map;

@Component
public class CacheRequestCallBack extends CacheBase{
    private RMapCache<String, Map<String, String>> dbWaitingCacheLogHistory;
    @Override
    public CacheGroup getGroup() {
        return CacheGroup.CacheRequestCallBack;
    }

    @Override
    protected RMapCache<String, Map<String, String>> getCacheLogHistory() {
        return dbWaitingCacheLogHistory;
    }

    @Getter
    private RSetCache<Long> idsRequestCallBack;
    @Getter
    private RSetCache<Long> idsRequestCallBackInProcessing;

    @PostConstruct
    public void innit() {
        this.idsRequestCallBack = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":idsRequestCallBack");
        this.idsRequestCallBackInProcessing = cacheHelper.getRSetCache(getGroup().getValue(), CACHE_PREFIX + ":idsRequestCallBackInProcessing");
    }
}
