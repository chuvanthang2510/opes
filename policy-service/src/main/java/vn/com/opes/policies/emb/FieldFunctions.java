package vn.com.opes.policies.emb;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;
import vn.com.opes.policies.dao.dto.BaseFieldValueDto;
import vn.com.opes.policies.dao.errors.OError;
import vn.com.opes.policies.emb.EmbContext;
import vn.com.opes.policies.emb.FuncFactory;
import vn.com.opes.policies.emb.funcs.AbstractFunc;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FieldFunctions implements Serializable {

    private final List<AbstractFunc> funcOnValues = new ArrayList<>();
    private final List<AbstractFunc> funcMandatory = new ArrayList<>();

    @Getter
    @JsonIgnore
    private final List<OError> errors = new ArrayList<>();

    private void addFunc(AbstractFunc func){
        if (func != null) {
            if (func.isMandatoryRunner()){
                funcMandatory.add(func);
            }
            else {
                funcOnValues.add(func);
            }
        }
    }

    public FieldFunctions(String validRule, EmbInstance embInstance) {
        if (StringUtils.hasText(validRule)) {
            if (validRule.contains("&")) {
                Arrays.stream(validRule.split("&")).forEach(e -> {
                    addFunc(embInstance.createFunc(e));
                });
            } else {
                addFunc(embInstance.createFunc(validRule));
            }

        }
    }

    private boolean _run(EmbContext context, BaseFieldValueDto field, List<AbstractFunc> runner){
        if (!runner.isEmpty()) {
            errors.clear();
            for (AbstractFunc func : runner) {
                if (!func.run(field, context)) {
                    if (func.isSoftCheck()){
                        context.addWarring(field);
                    }
                    else{
                        errors.addAll(field.getErrors());
                    }
                    field.getErrors().clear();
                }
            }
            return errors.isEmpty();
        }
        return true;
    }

    public boolean valueRun(EmbContext context, BaseFieldValueDto field) {
        return _run(context,field, funcOnValues);
    }

    public boolean mandatoryRun(EmbContext context, BaseFieldValueDto field) {
        return _run(context,field, funcMandatory);
    }

}
