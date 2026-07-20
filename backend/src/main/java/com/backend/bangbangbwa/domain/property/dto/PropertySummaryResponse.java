package com.backend.bangbangbwa.domain.property.dto;

import com.backend.bangbangbwa.domain.property.entity.Property;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PropertySummaryResponse {

    private Long propertyId;
    private String title;
    private String transactionType;
    private String roomType;

    /** 보증금 또는 매매가 (단위: 만원). 55000 = 5억 5천만원 */
    private Integer deposit;

    /** 월세 (단위: 만원). 매매·전세는 0 */
    private Integer monthlyRent;

    private String sigungu;
    private String dong;
    private String complexName;
    private Double area;
    private Integer floor;
    private Integer totalFloor;
    private String status;
    private Boolean saved;

    public static PropertySummaryResponse from(Property property) {
        return new PropertySummaryResponse(
                property.getId(),
                property.getTitle(),
                property.getTransactionType().getValue(),
                property.getRoomType().getValue(),
                property.getDeposit(),
                property.getMonthlyRent(),
                property.getSigungu(),
                property.getDong(),
                property.getComplexName(),
                property.getArea(),
                property.getFloor(),
                property.getTotalFloor(),
                property.getStatus().getValue(),
                // TODO(favorite): favorite_property 구현 후 로그인 유저 기준으로 채울 것
                false
        );
    }
}
