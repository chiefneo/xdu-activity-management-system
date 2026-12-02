package com.xdu.activity.mapper;

import com.xdu.activity.entity.Admin;
import org.apache.ibatis.annotations.Param;

public interface AdminMapper {

    Admin findByUsername(@Param("username") String username);

    Admin findById(@Param("id") Long id);

    int insert(Admin admin);

    int updatePasswordHash(@Param("id") Long id, @Param("passwordHash") String passwordHash);
}
