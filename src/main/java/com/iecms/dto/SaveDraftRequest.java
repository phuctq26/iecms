package com.iecms.dto;

import lombok.Data;
import java.util.List;

@Data
public class SaveDraftRequest {
    private String code;
    private List<ItemCountDTO> counts;

    @Data
    public static class ItemCountDTO {
        private int itemId;
        private Integer actualQty;
        private Integer defectiveQty;
        private String reason;
    }
}
