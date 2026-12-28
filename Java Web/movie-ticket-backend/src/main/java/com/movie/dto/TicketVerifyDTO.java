package com.movie.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 电子票核验请求
 */
@Data
public class TicketVerifyDTO {

    /** 支持电子票编号或二维码内容（MOVIETICKET|票号|座位） */
    @NotBlank(message = "核销码不能为空")
    private String code;
}
