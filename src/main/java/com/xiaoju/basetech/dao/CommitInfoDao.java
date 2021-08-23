package com.xiaoju.basetech.dao;

import com.xiaoju.basetech.entity.CommitInfoDTO;
import com.xiaoju.basetech.entity.ServiceInfoEntity;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface CommitInfoDao {

    /**
     *
     * @param commitInfoDTO
     * @return
     */
    int insertCommitInfo(@Param("commitInfoDTO") CommitInfoDTO commitInfoDTO);

    /**
     *
     * @param ref
     * @return
     */
    List<CommitInfoDTO> queryCommitInfo(@Param("projectName") String projectName,@Param("ref") String ref);

//    /**
//     *
//     * @param serviceInfoEntity
//     * @return
//     */
//    int updateServiceInfo(@Param("serviceInfoEntity") ServiceInfoEntity serviceInfoEntity);


}

