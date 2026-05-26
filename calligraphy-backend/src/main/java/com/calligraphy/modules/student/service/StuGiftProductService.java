package com.calligraphy.modules.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.student.entity.StuGiftProduct;
import com.calligraphy.modules.student.mapper.StuGiftProductMapper;
import com.calligraphy.modules.student.vo.GiftProductVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StuGiftProductService extends ServiceImpl<StuGiftProductMapper, StuGiftProduct> {

    private final SysEmployeeMapper employeeMapper;
    private final StudentPermissionChecker permissionChecker;

    public List<GiftProductVO> listByStudent(Long studentId) {
        List<StuGiftProduct> gifts = list(new LambdaQueryWrapper<StuGiftProduct>()
                .eq(StuGiftProduct::getStudentId, studentId)
                .eq(StuGiftProduct::getDeleted, 0)
                .orderByDesc(StuGiftProduct::getGiftDate));

        Map<Long, String> empNameMap = buildEmpNameMap();

        return gifts.stream().map(g -> {
            GiftProductVO vo = new GiftProductVO();
            vo.setId(g.getId());
            vo.setProductName(g.getProductName());
            vo.setGiftDate(g.getGiftDate());
            vo.setValidUntil(g.getValidUntil());
            vo.setStatus(g.getStatus());
            vo.setGrantedByName(empNameMap.getOrDefault(g.getGrantedBy(), ""));
            vo.setRemark(g.getRemark());
            return vo;
        }).collect(Collectors.toList());
    }

    public Long create(StuGiftProduct gift) {
        save(gift);
        return gift.getId();
    }

    public void update(Long id, StuGiftProduct giftUpdate) {
        StuGiftProduct existing = getById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.param("赠送产品不存在");
        }
        StuGiftProduct update = new StuGiftProduct();
        update.setId(id);
        if (giftUpdate.getProductName() != null) update.setProductName(giftUpdate.getProductName());
        if (giftUpdate.getGiftDate() != null) update.setGiftDate(giftUpdate.getGiftDate());
        if (giftUpdate.getValidUntil() != null) update.setValidUntil(giftUpdate.getValidUntil());
        if (giftUpdate.getStatus() != null) update.setStatus(giftUpdate.getStatus());
        if (giftUpdate.getRemark() != null) update.setRemark(giftUpdate.getRemark());
        updateById(update);
    }

    public void delete(Long id) {
        StuGiftProduct existing = getById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.param("赠送产品不存在");
        }
        removeById(id);
    }

    private Map<Long, String> buildEmpNameMap() {
        List<SysEmployee> employees = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getDeleted, 0));
        return employees.stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));
    }
}
