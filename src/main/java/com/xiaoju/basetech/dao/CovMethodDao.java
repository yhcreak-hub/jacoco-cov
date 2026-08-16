package com.xiaoju.basetech.dao;

import com.xiaoju.basetech.entity.CovMethodEntity;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

@Service
public interface CovMethodDao {
    int insertCovMethod(@Param("covMethodEntity") CovMethodEntity covMethodEntity);
    CovMethodEntity queryCovMethod(@Param("covMethodEntity") CovMethodEntity covMethodEntity);
    int updateCovMethod(@Param("covMethodEntity") CovMethodEntity covMethodEntity);
}
