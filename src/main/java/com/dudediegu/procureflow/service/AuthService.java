package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.vo.LoginVO;

public interface AuthService {

    //登录返回token
    LoginVO login(LoginDTO loginDTO);
}
