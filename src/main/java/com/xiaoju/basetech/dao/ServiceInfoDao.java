package com.xiaoju.basetech.dao;

import com.xiaoju.basetech.entity.ServiceInfoEntity;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

@Service
public interface ServiceInfoDao {

    /**
     * 只是环境用
     * @param serviceInfoEntity
     * @return
     */
    int insertServiceInfo(@Param("serviceInfoEntity") ServiceInfoEntity serviceInfoEntity);

    /**
     * 只是环境用
     * @param serviceName
     * @return
     */
    ServiceInfoEntity queryServiceInfo(@Param("serviceName") String serviceName);

    /**
     *
     * @param serviceInfoEntity
     * @return
     */
    int updateServiceInfo(@Param("serviceInfoEntity") ServiceInfoEntity serviceInfoEntity);


}

