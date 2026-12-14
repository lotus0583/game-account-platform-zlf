package com.zlf.gametrade.common.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * 分页响应结果（zlf / WEFW-XYES）。
 *
 * @param <T> 列表元素类型
 * @author zlf
 */
@Data
@Schema(description = "分页响应结果")
public class PageResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "总记录数", example = "36")
    private long total;

    @Schema(description = "当前页码", example = "1")
    private int pageNum;

    @Schema(description = "每页记录数", example = "10")
    private int pageSize;

    @Schema(description = "总页数", example = "4")
    private int pages;

    @Schema(description = "当前页数据")
    private List<T> list;

    public PageResult() {
    }

    public PageResult(long total, int pageNum, int pageSize, int pages, List<T> list) {
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.pages = pages;
        this.list = list;
    }

    public static <T> PageResult<T> empty(int pageNum, int pageSize) {
        return new PageResult<>(0L, pageNum, pageSize, 0, Collections.emptyList());
    }

    /**
     * 将 PageHelper 查询结果转换成业务 VO 分页结构。
     *
     * @param source      PageHelper 查询后的 List（或普通 List）
     * @param total       总记录数
     * @param pageNum     页码
     * @param pageSize    每页条数
     * @param converter   实体 -> VO 转换函数
     */
    public static <E, T> PageResult<T> of(List<E> source, long total, int pageNum, int pageSize,
                                          Function<E, T> converter) {
        List<T> list = source == null ? Collections.emptyList()
                : source.stream().map(converter).toList();
        int pages = pageSize <= 0 ? 0 : (int) Math.ceil((double) total / pageSize);
        return new PageResult<>(total, pageNum, pageSize, pages, list);
    }
}
