package com.zlf.gametrade.product.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 账号商品详情展示对象（商品服务）：列表字段 + 详情扩展字段。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "账号商品详情展示对象")
public class AccountDetailVO extends AccountListVO {

    @Schema(description = "账号详细描述")
    private String description;

    @Schema(description = "标签（逗号分隔）", example = "V10,全英雄,限定皮肤")
    private String tags;

    @Schema(description = "账号截图列表")
    private List<String> images;

    @Schema(description = "联系方式类型：WECHAT / QQ / PHONE", example = "WECHAT")
    private String contactType;

    @Schema(description = "联系方式内容", example = "zlf_seller_01")
    private String contactValue;

    @Schema(description = "外部展示/交易链接", example = "https://www.5173.com/item/ZL-game-king-0001")
    private String externalLink;

    @Schema(description = "审核意见", example = "账号资料齐全，审核通过")
    private String auditRemark;

    @Schema(description = "当前登录用户是否已收藏（未登录为 null）", example = "true")
    private Boolean favorited;

    /** 数据库中 images 字段的 JSON 文本（仅内部转换用，不对外输出） */
    @JsonIgnore
    @Schema(hidden = true)
    private String imagesJson;
}
