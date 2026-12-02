package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.dto.CollegeCreateRequest;
import com.xdu.activity.entity.College;
import com.xdu.activity.mapper.CollegeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CollegeService {

    private final CollegeMapper collegeMapper;
    private final IdGenerator idGenerator;

    public CollegeService(CollegeMapper collegeMapper, IdGenerator idGenerator) {
        this.collegeMapper = collegeMapper;
        this.idGenerator = idGenerator;
    }

    public List<College> listAll() {
        return collegeMapper.listAll();
    }

    public List<College> listEnabled() {
        return collegeMapper.listEnabled();
    }

    @Transactional
    public College create(CollegeCreateRequest req) {
        String trimmed = req.name().trim();
        if (trimmed.length() < 2) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学院名称去除空白后不少于 2 个字符");
        }
        if (collegeMapper.findByName(trimmed) != null) {
            throw new BusinessException(ErrorCode.CONFLICT_VERSION_OR_CAPACITY, "学院名称已存在：" + trimmed);
        }
        College college = new College();
        college.setId(idGenerator.nextId());
        college.setName(trimmed);
        college.setEnabled((short) 1);
        college.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        collegeMapper.insert(college);
        return college;
    }

    @Transactional
    public College toggleEnabled(Long id, boolean enabled) {
        College existing = collegeMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学院字典项不存在");
        }
        short flag = (short) (enabled ? 1 : 0);
        collegeMapper.updateEnabled(id, flag);
        existing.setEnabled(flag);
        return existing;
    }
}
