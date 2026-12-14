package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.dto.CategoryDTO;
import com.zlf.gametrade.product.service.CategoryService;
import com.zlf.gametrade.product.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 游戏分类接口（商品服务）。
 *
 * <p>查询为公开接口；新增/修改需要管理员权限（AOP @RequireAdmin 校验）。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "01-游戏分类", description = "游戏分类查询（公开）与维护（管理员）")
@RestController
@RequestMapping("/api/categories-zlf")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "查询游戏分类列表（公开）", description = "按排序值升序返回全部分类")
    @GetMapping
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.list());
    }

    @Operation(summary = "新增游戏分类（管理员）")
    @RequireAdmin
    @LogOperation("新增游戏分类")
    @PostMapping
    public Result<CategoryVO> create(@Valid @RequestBody CategoryDTO dto) {
        return Result.ok(categoryService.create(dto));
    }

    @Operation(summary = "修改游戏分类（管理员）")
    @RequireAdmin
    @LogOperation("修改游戏分类")
    @PutMapping("/{id}")
    public Result<CategoryVO> update(
            @Parameter(description = "分类编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody CategoryDTO dto) {
        return Result.ok(categoryService.update(id, dto));
    }
}
