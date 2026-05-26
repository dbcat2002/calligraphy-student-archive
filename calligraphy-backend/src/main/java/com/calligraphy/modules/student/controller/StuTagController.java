package com.calligraphy.modules.student.controller;

import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.StudentTagDTO;
import com.calligraphy.modules.student.entity.StuTag;
import com.calligraphy.modules.student.service.StuTagService;
import com.calligraphy.modules.student.vo.TagVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tag")
@RequiredArgsConstructor
public class StuTagController {

    private final StuTagService tagService;

    @GetMapping("/list")
    @RequiresPerm("student:view")
    public R<List<TagVO>> list() {
        return R.ok(tagService.listAll());
    }

    @PostMapping
    @RequiresPerm("student:tag")
    @OperationLog(action = "create_tag", target = "tag")
    public R<Long> create(@RequestBody StuTag tag) {
        return R.ok(tagService.create(tag));
    }

    @PutMapping("/{id}")
    @RequiresPerm("student:tag")
    @OperationLog(action = "update_tag", target = "tag")
    public R<Void> update(@PathVariable Long id, @RequestBody StuTag tag) {
        tagService.update(id, tag);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("student:tag")
    @OperationLog(action = "delete_tag", target = "tag")
    public R<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return R.ok();
    }

    @PostMapping("/student/{studentId}")
    @RequiresPerm("student:tag")
    @OperationLog(action = "add_student_tags", target = "student")
    public R<Void> addStudentTags(@PathVariable Long studentId, @Valid @RequestBody StudentTagDTO dto) {
        tagService.addStudentTags(studentId, dto.getTagIds());
        return R.ok();
    }

    @DeleteMapping("/student/{studentId}/{tagId}")
    @RequiresPerm("student:tag")
    @OperationLog(action = "remove_student_tag", target = "student")
    public R<Void> removeStudentTag(@PathVariable Long studentId, @PathVariable Long tagId) {
        tagService.removeStudentTag(studentId, tagId);
        return R.ok();
    }
}
