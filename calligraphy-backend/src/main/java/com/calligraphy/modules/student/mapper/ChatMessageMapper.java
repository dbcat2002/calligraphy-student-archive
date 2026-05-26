package com.calligraphy.modules.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.calligraphy.modules.student.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    @Select("SELECT DISTINCT employee_id FROM chat_message WHERE student_id = #{studentId} AND employee_id IS NOT NULL ORDER BY employee_id")
    List<Long> selectDistinctEmployeeIds(@Param("studentId") Long studentId);
}
