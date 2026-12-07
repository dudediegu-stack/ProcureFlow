package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.vo.LoginVO;
import com.dudediegu.procureflow.vo.UserInfoVO;

public interface AuthService {

    /** 登录：校验账号密码，签发 token，返回 token + 用户上下文 */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 当前用户是谁（GET /auth/me 的业务层）。
     *
     * <p>参数 userId 必须由调用方（Controller）从服务端认证上下文取得，
     * 绝不能来自请求参数/请求体——那是契约文档「不信任客户端传入身份」的红线：
     * 一旦允许 ?userId=3，任何人都能冒充 3 号拿资料，第 4 周「员工只能看本人申请」也会跟着失守。
     */
    UserInfoVO getMe(Long userId);
}
