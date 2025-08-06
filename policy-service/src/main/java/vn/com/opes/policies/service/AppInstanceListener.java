//package vn.com.opes.policies.service;
//
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.event.ContextRefreshedEvent;
//import org.springframework.context.event.EventListener;
//import org.springframework.stereotype.Component;
//
//
//@Slf4j
//@Component
//public class AppInstanceListener {
//
//    public static int counter;
//
//    @Autowired
//    private ObjectMapper objectMapper;
//
//    @EventListener
//    public void onApplicationEvent(ContextRefreshedEvent event) {
//        log.info("Increment counter");
//        counter++;
////        try {
////            log.info(objectMapper.writeValueAsString(event));
////        } catch (JsonProcessingException e) {
////            e.printStackTrace();
////        }
//    }
//}
