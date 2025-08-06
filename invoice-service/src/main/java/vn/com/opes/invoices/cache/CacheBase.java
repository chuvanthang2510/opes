package vn.com.opes.invoices.cache;

import org.redisson.api.RMapCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import vn.com.opes.integration.redisson.CacheHelper;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public abstract class CacheBase {
    @Value("${spring.application.name}")
    protected String instanceName;

    @Value("${caches.prefixName}")
    protected String CACHE_PREFIX;

    public String getAppInstanceName() {
        return instanceName;
    }

    @Autowired
    protected CacheHelper cacheHelper;


    protected boolean hasSetCacheHistoryLog(String progCode, String historyKey) {
        RMapCache<String, Map<String, String>> historyLog = getCacheLogHistory();
        if (historyLog.containsKey(progCode)) {
            return historyLog.get(progCode).containsKey(historyKey);
        }
        return false;
    }

    protected void updateCacheHistoryLog(String progCode, String historyKey) {
        RMapCache<String, Map<String, String>> historyLog = getCacheLogHistory();
        Map<String, String> map = historyLog.computeIfAbsent(progCode, v -> new HashMap<>());
        map.put(historyKey, Instant.now().toString());
        historyLog.put(progCode, map);
    }

    protected void cleanCacheHistoryLog(String progCode, String historyKey) {
        RMapCache<String, Map<String, String>> historyLog = getCacheLogHistory();
        Map<String, String> map = historyLog.computeIfAbsent(progCode, v -> new HashMap<>());
        if (!map.isEmpty()) {
            map.remove(historyKey);
        }

        if (map.isEmpty()) {
            historyLog.remove(progCode);
        } else {
            historyLog.put(progCode, map);
        }
    }

    public abstract CacheGroup getGroup();

    protected abstract RMapCache<String, Map<String, String>> getCacheLogHistory();


    public void cleanHistoryLog() {
        getCacheLogHistory().clear();
    }

    public Object historyLogValues() {
        return getCacheLogHistory();
    }

    public Set<String> allKeys() {
        return cacheHelper.allKeyOfGroup(getGroup().getValue()).keySet();
    }
}
