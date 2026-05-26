package com.calligraphy.modules.student.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.ChatMessageQueryDTO;
import com.calligraphy.modules.student.service.ChatMessageService;
import com.calligraphy.modules.student.vo.ChatMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatMessageController {

    private final ChatMessageService chatMessageService;

    @PostMapping("/messages/by-student")
    @RequiresPerm("chat:view")
    public R<IPage<ChatMessageVO>> byStudent(@RequestBody ChatMessageQueryDTO dto) {
        return R.ok(chatMessageService.queryByStudent(dto));
    }

    @GetMapping("/messages/conversations")
    @RequiresPerm("chat:view")
    public R<Map<String, Object>> conversations(@RequestParam Long studentId) {
        return R.ok(chatMessageService.getConversationSummary(studentId));
    }

    @PostMapping("/message/{id}/mark-important")
    @RequiresPerm("chat:mark_important")
    @OperationLog(action = "mark_important", target = "chat")
    public R<Void> markImportant(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        chatMessageService.markImportant(id, reason);
        return R.ok();
    }

    @PostMapping("/message/{id}/unmark-important")
    @RequiresPerm("chat:mark_important")
    @OperationLog(action = "unmark_important", target = "chat")
    public R<Void> unmarkImportant(@PathVariable Long id) {
        chatMessageService.unmarkImportant(id);
        return R.ok();
    }
}
