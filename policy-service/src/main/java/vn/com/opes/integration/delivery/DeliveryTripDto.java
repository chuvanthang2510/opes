package vn.com.opes.integration.delivery;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeliveryTripDto {
    private String bookingID;
    private String customerName;
    private String customerPhone;
    private String customerEmail;
    private String vehicleNumber;
    private String startTime;
    private String estimatedEndTime;
    private Double totalDistance;
    private Long totalInsuranceFee;
    private Integer cityId;
    private DeliveryOriginalPlaceDto originPlace;
    private List<DeliveryDestinationPlaceDto> destinationPlaces;

    private Boolean businessAccount;
    private String pkgCode;
    private String endTime;
    private String status;

    // for synchronizing data from the policies-service
    private Long polAmount;
    private String polCertCode;
    private String macCode;
    private Long opesFee;
    private String opesPolNo;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static final class DeliveryDestinationPlaceDto {
        private String id;
        private String name;
        private String reason;
        private String status;
        private List<String> images;
        private Double distance;
        private Long insuranceFee;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static final class DeliveryOriginalPlaceDto {
        private String id;
        private String name;
        private String reason;
        private String status;
        private List<String> images;
    }
}
