package com.xdu.activity.mapper;

import com.xdu.activity.entity.College;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CollegeMapper {

    List<College> listAll();

    List<College> listEnabled();

    College findById(@Param("id") Long id);

    College findByName(@Param("name") String name);

    int insert(College college);

    int updateEnabled(@Param("id") Long id, @Param("enabled") short enabled);
}
