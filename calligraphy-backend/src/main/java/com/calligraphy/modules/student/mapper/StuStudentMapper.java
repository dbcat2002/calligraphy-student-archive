package com.calligraphy.modules.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.calligraphy.modules.student.entity.StuStudent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface StuStudentMapper extends BaseMapper<StuStudent> {

    @Update("UPDATE stu_student SET current_supervisor_id = #{supervisorId} WHERE current_owner_id = #{ownerId} AND deleted = 0")
    int updateSupervisorByOwner(@Param("ownerId") Long ownerId, @Param("supervisorId") Long supervisorId);
}
