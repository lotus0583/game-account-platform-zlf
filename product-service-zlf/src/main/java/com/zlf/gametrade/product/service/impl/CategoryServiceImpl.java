package com.zlf.gametrade.product.service.impl;

import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.product.converter.CategoryConverter;
import com.zlf.gametrade.product.dto.CategoryDTO;
import com.zlf.gametrade.product.entity.GameCategoryZlf;
import com.zlf.gametrade.product.mapper.CategoryMapper;
import com.zlf.gametrade.product.service.CategoryService;
import com.zlf.gametrade.product.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 游戏分类业务实现（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryServiceImpl.class);

    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryVO> list() {
        return categoryMapper.selectList().stream().map(CategoryConverter::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO create(CategoryDTO dto) {
        UserContext.requireAdmin();
        String code = dto.getCode().trim();
        if (categoryMapper.selectByCode(code) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "分类编码已存在：" + code);
        }
        LocalDateTime now = LocalDateTime.now();
        GameCategoryZlf entity = new GameCategoryZlf();
        entity.setName(dto.getName().trim());
        entity.setCode(code);
        entity.setDescription(dto.getDescription());
        entity.setIcon(dto.getIcon());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        categoryMapper.insert(entity);
        log.info("[ZLF-商品服务] 新增游戏分类 id={} code={}", entity.getId(), code);
        return CategoryConverter.toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO update(Long id, CategoryDTO dto) {
        UserContext.requireAdmin();
        GameCategoryZlf entity = categoryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        String code = dto.getCode() == null ? null : dto.getCode().trim();
        if (StringUtils.hasText(code) && !code.equals(entity.getCode())) {
            GameCategoryZlf sameCode = categoryMapper.selectByCode(code);
            if (sameCode != null && !sameCode.getId().equals(id)) {
                throw new BusinessException(ResultCode.CONFLICT, "分类编码已存在：" + code);
            }
        }
        GameCategoryZlf update = new GameCategoryZlf();
        update.setId(id);
        update.setName(dto.getName());
        update.setCode(code);
        update.setDescription(dto.getDescription());
        update.setIcon(dto.getIcon());
        update.setSort(dto.getSort());
        update.setStatus(dto.getStatus());
        categoryMapper.update(update);
        log.info("[ZLF-商品服务] 修改游戏分类 id={}", id);
        return CategoryConverter.toVO(categoryMapper.selectById(id));
    }
}
