package vn.com.opes.policies.com;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import vn.com.opes.policies.emb.refs.ObjFile;


@Slf4j
public final class Base64Component {
    public static ObjFile convertBase64(String fileName, String strBase64){
        try {
            if (Base64.isBase64(strBase64)){
                return new ObjFile(Base64.decodeBase64(strBase64),fileName);
            }
        }
        catch (Exception ex){
            log.error("decode base64",ex);
        }
        return null;
    }


}
