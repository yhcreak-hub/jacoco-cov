package com.xiaoju.basetech.dao;

import com.xiaoju.basetech.entity.CovApiMethodContrastEntity;
import com.xiaoju.basetech.entity.CovMethodEntity;
import com.xiaoju.basetech.entity.ServiceInfoEntity;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

@Service
public interface CovApiMethodContrastDao {

    /**
     * 只是环境用
     * @param
     * @return
     */
    int insertCovApiMethodContrast(@Param("covApiMethodContrastEntity") CovApiMethodContrastEntity covApiMethodContrastEntity);

    /**
     * 只是环境用
     * @param jobRecordUuid
     * @return
     */
    CovApiMethodContrastEntity queryCovApiMethodContrast(@Param("jobRecordUuid") String jobRecordUuid);

    /**
     *
     * @param
     * @return
     */
    int updateCovApiMethodContrast(@Param("covApiMethodContrastEntity") CovApiMethodContrastEntity covApiMethodContrastEntity);


}

