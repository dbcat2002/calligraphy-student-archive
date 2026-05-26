package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.student.entity.StuStudentTag;
import com.calligraphy.modules.student.entity.StuTag;
import com.calligraphy.modules.student.mapper.StuStudentTagMapper;
import com.calligraphy.modules.student.mapper.StuTagMapper;
import com.calligraphy.modules.student.vo.TagVO;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StuTagService extends ServiceImpl<StuTagMapper, StuTag> {

    private final StuStudentTagMapper studentTagMapper;
    private final StudentPermissionChecker permissionChecker;

    public List<TagVO> listAll() {
        List<StuTag> tags = list(new LambdaQueryWrapper<StuTag>()
                .eq(StuTag::getDeleted, 0)
                .eq(StuTag::getStatus, 1)
                .orderByAsc(StuTag::getTagCategory)
                .orderByAsc(StuTag::getSortOrder));

        return tags.stream().map(t -> {
            TagVO vo = new TagVO();
            vo.setId(t.getId());
            vo.setTagName(t.getTagName());
            vo.setTagColor(t.getTagColor());
            vo.setTagCategory(t.getTagCategory());
            vo.setSortOrder(t.getSortOrder());
            vo.setStatus(t.getStatus());
            vo.setCreatedAt(t.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    public Long create(StuTag tag) {
        // Check uniqueness
        StuTag existing = getOne(new LambdaQueryWrapper<StuTag>()
                .eq(StuTag::getTagName, tag.getTagName())
                .eq(StuTag::getDeleted, 0));
        if (existing != null) {
            throw BusinessException.param("标签名称已存在");
        }
        tag.setStatus(1);
        save(tag);
        return tag.getId();
    }

    public void update(Long id, StuTag tagUpdate) {
        StuTag existing = getById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.param("标签不存在");
        }
        StuTag update = new StuTag();
        update.setId(id);
        if (tagUpdate.getTagName() != null) update.setTagName(tagUpdate.getTagName());
        if (tagUpdate.getTagColor() != null) update.setTagColor(tagUpdate.getTagColor());
        if (tagUpdate.getTagCategory() != null) update.setTagCategory(tagUpdate.getTagCategory());
        if (tagUpdate.getSortOrder() != null) update.setSortOrder(tagUpdate.getSortOrder());
        if (tagUpdate.getStatus() != null) update.setStatus(tagUpdate.getStatus());
        updateById(update);
    }

    public void delete(Long id) {
        StuTag existing = getById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.param("标签不存在");
        }
        removeById(id);
        // Also remove student_tag associations
        studentTagMapper.delete(new LambdaQueryWrapper<StuStudentTag>()
                .eq(StuStudentTag::getTagId, id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void addStudentTags(Long studentId, List<Long> tagIds) {
        Long userId = StpUtil.getLoginIdAsLong();
        permissionChecker.assertCanEdit(userId, studentId);

        for (Long tagId : tagIds) {
            // Check if already exists
            StuStudentTag existing = studentTagMapper.selectOne(
                    new LambdaQueryWrapper<StuStudentTag>()
                            .eq(StuStudentTag::getStudentId, studentId)
                            .eq(StuStudentTag::getTagId, tagId));
            if (existing == null) {
                StuStudentTag st = new StuStudentTag();
                st.setStudentId(studentId);
                st.setTagId(tagId);
                st.setSourceType("manual");
                st.setCreatedBy(userId);
                studentTagMapper.insert(st);
            }
        }
    }

    public void removeStudentTag(Long studentId, Long tagId) {
        Long userId = StpUtil.getLoginIdAsLong();
        permissionChecker.assertCanEdit(userId, studentId);

        studentTagMapper.delete(new LambdaQueryWrapper<StuStudentTag>()
                .eq(StuStudentTag::getStudentId, studentId)
                .eq(StuStudentTag::getTagId, tagId));
    }
}
