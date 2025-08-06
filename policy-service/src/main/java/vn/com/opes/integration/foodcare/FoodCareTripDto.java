package vn.com.opes.integration.foodcare;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FoodCareTripDto {
    private String bookingID;
    private String buyerName;
    private String buyerPhone;
    private String buyerEmail;
    private String vehicleNumber;
    private String startTime;
    private String estimatedEndTime;
    private String originPlace;
    private String destinationPlace;
    private Integer sendAsGift;
    private String receiverName;
    private String receiverPhone;
    private String zoneGroup;
    private Double distance;
    private String certCode;
    private String polNo;

    private String endTime;
    private Instant expireTimeCv1;
    private Instant expireTimeCv2;

    private String status;
    private String source;

    private Long fee;
    private Long totalFee;
    private Long amount;
}
