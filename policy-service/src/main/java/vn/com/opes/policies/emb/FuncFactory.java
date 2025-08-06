package vn.com.opes.policies.emb;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.secure.CryptoHelper;
import vn.com.opes.policies.emb.funcs.*;
import vn.com.opes.properties.VpBankKeyProperties;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public final class FuncFactory {

    @Autowired
    private MonitoringServices monitoringServices;

    private static final Map<String,AbstractFunc> funcMapper = new ConcurrentHashMap<>();

    private static AbstractFunc funcMaker(String funcTemplate){
        AbstractFunc func = null;
        if (funcTemplate.startsWith("#")){
            if (funcTemplate.startsWith("#oCarPkg")){
                func = new FuncOCarPkg(funcTemplate.substring(8));
            }
            else if (funcTemplate.startsWith("#eTplPkg")){
                func = new FuncETplPkg(funcTemplate.substring(8));
            }
            else if (funcTemplate.startsWith("#taxCode")){
                func = new FuncTaxCode(funcTemplate.substring(8));
            }
            else if (funcTemplate.startsWith("#imgConvert")){
                func = new FuncImgConvert(funcTemplate.substring(11));
            }
            else if (funcTemplate.startsWith("#ageRange")){
                func = new FuncAgeRange(funcTemplate.substring(9), FuncAgeRange.YEAR, false);
            }
            else if (funcTemplate.startsWith("#softYearRange")){
                func = new FuncAgeRange(funcTemplate.substring(14),FuncAgeRange.YEAR, true);
            }
            else if (funcTemplate.startsWith("#softMonthRange")){
                func = new FuncAgeRange(funcTemplate.substring(15),FuncAgeRange.MONTH, true);
            }
            else if (funcTemplate.startsWith("#softDayRange")){
                func = new FuncAgeRange(funcTemplate.substring(13),FuncAgeRange.DAY, true);
            }
            else if (funcTemplate.startsWith("#yearRange")){
                func = new FuncAgeRange(funcTemplate.substring(10),FuncAgeRange.YEAR,false);
            }
            else if (funcTemplate.startsWith("#monthRange")){
                func = new FuncAgeRange(funcTemplate.substring(11),FuncAgeRange.MONTH,false);
            }
            else if (funcTemplate.startsWith("#dayRange")){
                func = new FuncAgeRange(funcTemplate.substring(9),FuncAgeRange.DAY,false);
            }
            else if (funcTemplate.startsWith("#futureYearRange")){
                func = new FuncAgeRange(funcTemplate.substring(16),FuncAgeRange.YEAR,false, true);
            }
            else if (funcTemplate.startsWith("#futureMonthRange")){
                func = new FuncAgeRange(funcTemplate.substring(17),FuncAgeRange.MONTH,false, true);
            }
            else if (funcTemplate.startsWith("#futureDayRange")){
                func = new FuncAgeRange(funcTemplate.substring(15),FuncAgeRange.DAY,false, true);
            }
            else if (funcTemplate.startsWith("#transform")){
                func = new FuncTransform(funcTemplate.substring(10));
            }
            else if (funcTemplate.startsWith("#increase")){
                func = new FuncIncrease(funcTemplate.substring(9));
            }
            else if (funcTemplate.startsWith("#assignTo")){
                func = new FuncAssignTo(funcTemplate.substring(9));
            }
            else if (funcTemplate.startsWith("#softRange")){
                func = new FuncRange(funcTemplate.substring(10), true);
            }
            else if (funcTemplate.startsWith("#range")){
                func = new FuncRange(funcTemplate.substring(6), false);
            }
            else if (funcTemplate.startsWith("#softLen")){
                func = new FuncLength(funcTemplate.substring(8), true);
            }
            else if (funcTemplate.startsWith("#len")){
                func = new FuncLength(funcTemplate.substring(4), false);
            }
            else if (funcTemplate.startsWith("#softIn(")){
                func = new FuncIn(funcTemplate.substring(7), true);
            }
            else if (funcTemplate.startsWith("#in(")){
                func = new FuncIn(funcTemplate.substring(3), false);
            }
            else if (funcTemplate.startsWith("#lockToProcess(")){
                func = new FuncLockProcess(funcTemplate.substring(14));
            }
            else if (funcTemplate.startsWith("#cParams")){
                func = new FuncCParams(funcTemplate.substring(8));
            }
            else if (funcTemplate.startsWith("#addPrefix")){
                func = new FuncAddPrefix(funcTemplate.substring(10));
            }
            else if (funcTemplate.startsWith("#bePlaces")){
                func = new FuncBePlaces(funcTemplate.substring(9));
            }
            else if (funcTemplate.startsWith("#mandatoryOn")){
                func = new FuncMandatoryOn(funcTemplate.substring(12));
            }
            else if (funcTemplate.startsWith("#valueMaxMin")){
                func = new FuncValueMaxMin(funcTemplate.substring(12), false);
            }
            else if (funcTemplate.startsWith("#uccPremium")){
                func = new FunUCCPremium();
            }
            else if (funcTemplate.startsWith("#compare")){
                func = new FuncCompare(funcTemplate.substring(8), false);
            }
            else if (funcTemplate.startsWith("#softCompare")){
                func = new FuncCompare(funcTemplate.substring(12), true);
            }

            // #vpbEncrypt(!key.vpbRB)
            else if (funcTemplate.startsWith("#vpbEncrypt")){
                func = new FuncVpbEncrypt(funcTemplate.substring(11));
            }
            // #vpbDecrypt(!key.vpbRB)
            else if (funcTemplate.startsWith("#vpbDecrypt")){
                func = new FuncVpbDecrypt(funcTemplate.substring(11));
            }
        }
        return func;
    }

    public static AbstractFunc createFunction(String funcTemplate){
        if (!StringUtils.hasText(funcTemplate)){
            return null;
        }
        var func = funcMapper.computeIfAbsent(CryptoHelper.md5(funcTemplate), v -> funcMaker(funcTemplate));
        if (func == null){
            func = new ThruExImplement(funcTemplate);
        }
        return func;
    }


    public AbstractFunc createFunc(String funcTemplate){
        if (!StringUtils.hasText(funcTemplate)){
            return null;
        }
        try {
            var func = funcMapper.computeIfAbsent(CryptoHelper.md5(funcTemplate), v -> funcMaker(funcTemplate));
            if (func == null){
                func = new ThruExImplement(funcTemplate);
            }
            return func;
        }
        catch (Exception ex){
            monitoringServices.sendError("createValidFunc", List.of(funcTemplate), ex);
            log.error("createValidFunc: {}",funcTemplate,ex);
            return null;
        }

    }
}
