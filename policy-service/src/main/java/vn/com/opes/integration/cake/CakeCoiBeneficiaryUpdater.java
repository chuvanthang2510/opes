package vn.com.opes.integration.cake;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.commons.lang3.time.DateUtils;
import org.redisson.api.RQueue;
import org.redisson.api.RSetCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.docengine.DocEngineClientService;
import vn.com.opes.integration.docengine.dto.DocResultDto;
import vn.com.opes.integration.docengine.dto.Priority;
import vn.com.opes.integration.redisson.CacheHelper;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.integration.utils.StringUtil;
import vn.com.opes.policies.dao.cache.program.ProgFilesCache;
import vn.com.opes.policies.dao.domain.PolFileChange;
import vn.com.opes.policies.dao.domain.PolLogChanges;
import vn.com.opes.policies.dao.dto.polchanges.PolLogChangeDto;
import vn.com.opes.policies.dao.enums.PolStatus;
import vn.com.opes.policies.dao.enums.TemplateName;
import vn.com.opes.policies.dao.repos.PolASumRepo;
import vn.com.opes.policies.dao.repos.PolFileChangeRepo;
import vn.com.opes.policies.dao.repos.PolLogChangesRepo;
import vn.com.opes.policies.emb.EmbInstance;
import vn.com.opes.policies.kame.cmd.PolLogChangeCommand;
import vn.com.opes.policies.kame.cmd.pols.PolicyCommand;
import vn.com.opes.policies.kame.cmd.pols.PolicyFileCommand;

import javax.annotation.PostConstruct;
import javax.persistence.EntityNotFoundException;
import javax.transaction.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class CakeCoiBeneficiaryUpdater {

    private static final String CACHE_GROUP = "CAKE_COI";
    private static final int THRESHOLD_NUMBER_ID = 1000;

    @Value("${cake.coi.endorsement.template}")
    private String endorsementTemplate;

    @Value("${cake.coi.progCode}")
    private String cakeProgCode;

    private final PolLogChangesRepo polLogChangesRepo;
    private final PolASumRepo polASumRepo;
    private final EmbInstance embInstance;
    private final PolFileChangeRepo polFileChangeRepo;
    private final PolicyFileCommand policyFileCommand;
    private final ProgFilesCache progFilesCache;
    private final DocEngineClientService docEngineClientService;

    private RQueue<LocalDate> waitingDate;
    private RQueue<Long> waitingPolSumId;
    private final CacheHelper cacheHelper;

    @PostConstruct
    public void init() {
        waitingDate = cacheHelper.getRQueue(CACHE_GROUP, CACHE_GROUP + ":waitingDate");
        waitingPolSumId = cacheHelper.getRQueue(CACHE_GROUP, CACHE_GROUP + ":waitingPolSumId");

    }

    public void triggerTask(LocalDate from, LocalDate to) {
        while (from.isBefore(to)) {
            if (!waitingDate.contains(from)) {
                log.info("CAKE-COI, add date {} to scanWaitingDateQueue", from);
                waitingDate.add(from);
            }

            from = from.plusDays(1);
        }
    }

    @Scheduled(cron = "${cake.coi.job.scanDate}")
    @SchedulerLock(name = CACHE_GROUP + "scanWaitingDateQueue", lockAtLeastFor = "1m", lockAtMostFor = "3m")
    public void scanWaitingDateQueue() {
        if (waitingPolSumId.size() > THRESHOLD_NUMBER_ID) return;

        var fromDate = waitingDate.poll();
        if (fromDate == null) return;

        log.info("CAKE-COI, scanWaitingDateQueue() on date {}", fromDate);

        var toDate = fromDate.plusDays(1);

        var polSumIdList = polASumRepo.findPolSumIdByProgCodeAndEffectiveDateInRage(cakeProgCode,
                PolStatus.ACTIVE,
                fromDate.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant(),
                toDate.atStartOfDay(DateTimeUtil.ZONE_ID_HANOI).toInstant());

        if (!CollectionUtils.isEmpty(polSumIdList)) {
            waitingPolSumId.addAll(polSumIdList);
        }
    }

    @Scheduled(cron = "${cake.coi.job.scanTask}")
    @SchedulerLock(name = CACHE_GROUP + "scanWaitingWaitingPolIdQueue", lockAtLeastFor = "1s", lockAtMostFor = "5s")
    public void scanWaitingWaitingPolIdQueue() {
        var polSumId = waitingPolSumId.poll();
        if (polSumId == null) return;

        generateEndorsement(polSumId, false, true);
    }

    public void generateEndorsementByPolNo(String polNo, boolean shouldRegenerateTemplate, boolean haveToActive) {
        var polAsum = polASumRepo.findOneByPolNo(polNo).orElseThrow(() -> new EntityNotFoundException(polNo + " is not found"));
        generateEndorsement(polAsum.getPolSumId(), shouldRegenerateTemplate, haveToActive);
    }

    public void generateEndorsement(Long polSumId, boolean shouldRegenerateTemplate, boolean haveToActive) {
        log.info("CAKE-COI, generate the endorsement for the polSumId {}", polSumId);
        var polAsum = polASumRepo.findOneByPolSumId(polSumId).orElseThrow(() -> new EntityNotFoundException());
        if (haveToActive && !polAsum.getStatus().equals(PolStatus.ACTIVE)) return;

        PolLogChanges polLogChange = polLogChangesRepo.findAllByPolSumId(polSumId)
                .stream()
                .filter(l -> "update-ben".equals(l.getLastUpdateBy()))
                .findAny()
                .orElse(new PolLogChanges());

        if (polLogChange.getId() == null) {
            polLogChange.setPolSumId(polSumId);
            polLogChange.setIsDelete(false);
            polLogChange.setLastUpdateBy("update-ben");
            polLogChange.setProgCode(polAsum.getProgCode());
            polLogChange.setFuncName("OP_POL_UPDATE");
            polLogChange.setApproveCode("ENDORSE_APPROVED");
            polLogChange.setChangeStatus("APPROVED");
            polLogChange.setHasEndorseNumber(true);

            polLogChangesRepo.saveAndFlush(polLogChange);

            var endorseNumber = embInstance.pkgPolicyFunc().createEndorseNumber(polLogChange.getPolSumId(), polLogChange.getId());
            polLogChange.setPolEndorseNumber(endorseNumber);
        }

        PolFileChange polFileChange = updateFileChangesLog(polLogChange);
        if (polFileChange.getFileStatus().equals("DONE") && !shouldRegenerateTemplate) return;


        var isFileGenerationSuccessful = generateFile(polLogChange, polFileChange, polAsum.getChannel());
        if (isFileGenerationSuccessful && !polFileChange.getFileStatus().equals("DONE")) {
            polFileChange.setFileStatus("DONE");
            polFileChange.setInsertBy(Optional.ofNullable(polFileChange.getInsertBy()).orElse("system-db"));
            polFileChangeRepo.save(polFileChange);
        }
    }

    private boolean generateFile(PolLogChanges polLogChange, PolFileChange polFileChange, String channel) {
        var templates = progFilesCache.getByProgCodeFuncName(polLogChange.getProgCode(), "CREATE", channel);
        if (templates.containsKey(TemplateName.FILE_CERT)) {
            var listDocTemplate = policyFileCommand.policyDocTemplate(
                    "CREATE",
                    polLogChange.getProgCode(),
                    polLogChange.getPolSumId(),
                    channel,
                    null,
                    templates.get(TemplateName.FILE_CERT)
            );

            for (var docDataDto : listDocTemplate) {
                docDataDto.setFCode(polFileChange.getFileCode());
                docDataDto.setName(endorsementTemplate);
                DocResultDto data = docEngineClientService.makeDocument(polFileChange.getInsertTime(), docDataDto, docDataDto.getTagCode(), Priority.ofValue(docDataDto.getPriority()));
                if (data != null) {
                    return true;
                }
            }
        }

        return false;
    }

    private PolFileChange updateFileChangesLog(PolLogChanges change) {
        var fileCheck = polFileChangeRepo.findOneByChangeId(change.getId());
        if (fileCheck.isEmpty()) {
            var fileChange = new PolFileChange();
            var extension = StringUtil.getExtension(change.getPolEndorseNumber());
            if (!StringUtils.hasText(extension)) {
                extension = "SDBS";
            }
            String fCode = embInstance.fileCodeAndUrl(extension);
            fileChange.setInsertBy(change.getInsertBy());
            fileChange.setInsertTime(Instant.now());

            fileChange.setChangeId(change.getId());
            fileChange.setSumId(change.getPolSumId());
            fileChange.setPolNoNew(change.getPolEndorseNumber());
            fileChange.setFuncName(change.getFuncName());
            fileChange.setPolProgCode(change.getProgCode());
            fileChange.setFileCode(fCode);
            fileChange.setFileStatus("CREATE");

            return polFileChangeRepo.saveAndFlush(fileChange);
        } else {
            return fileCheck.get();
        }
    }


}
