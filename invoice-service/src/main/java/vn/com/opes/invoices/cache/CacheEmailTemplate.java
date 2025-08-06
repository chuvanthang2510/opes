package vn.com.opes.invoices.cache;

import lombok.RequiredArgsConstructor;
import org.redisson.api.RMapCache;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.costs.EmailType;
import vn.com.opes.invoices.dao.domain.EmailTemplate;
import vn.com.opes.invoices.dao.repos.EmailTemplateRepo;

import javax.annotation.PostConstruct;
import javax.validation.constraints.NotNull;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CacheEmailTemplate extends CacheBase {

    private final EmailTemplateRepo emailTemplateRepo;

    private RMapCache<String, String> emailTemplateCache;

    @PostConstruct
    public void init() {
        this.emailTemplateCache = cacheHelper.getRMapCache(getGroup().getValue(), CACHE_PREFIX + ":emailTemplateCache");

    }

    public String getTemplate(@NotNull String progCode, @NotNull EmailType emailType) {
        var key = String.join(":", progCode, emailType.getValue());
        var template = emailTemplateCache.get(key);
        if (StringUtils.isEmpty(template)) {
            template = emailTemplateRepo.findFirstByProgCodeAndType(progCode, emailType.getValue()).map(EmailTemplate::getEmailTemplate).orElse(null);
            if (StringUtils.hasText(template)) {
                emailTemplateCache.put(key, template);
            }
        }

        return template;
    }

    @Override
    public CacheGroup getGroup() {
        return CacheGroup.CacheEmailTemplate;
    }

    @Override
    protected RMapCache<String, Map<String, String>> getCacheLogHistory() {
        return null;
    }
}
