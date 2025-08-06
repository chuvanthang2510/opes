package vn.com.opes.invoices.cache;

import lombok.Getter;

public enum CacheGroup {
    CacheInvoices( "CacheInvoices"), //default on new policy
    CacheDbWaiting( "CacheDbWaiting"), //default on new policy
    CacheDbProdSummary( "CacheDbProdSummary"), //default on new policy
    CacheConfig( "CacheConfig"),
    CacheRequestCallBack("CacheRequestCallBack"),//default on new policy
    CacheEmailTemplate("CacheEmailTemplate"),//default on new policy
    ;
    @Getter
    private final String value;
    CacheGroup(String value) {
        this.value = value;
    }
}
