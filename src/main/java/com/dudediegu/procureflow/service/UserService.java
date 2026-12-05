
package com.dudediegu.procureflow.service;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;

import java.util.List;

public interface UserService {
    //根据用户id查询其对应的职位
    Result<List<RoleVO>> roles(Long userId);
}
