package com.dudediegu.procureflow.utils;

import com.dudediegu.procureflow.vo.RoleVO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

@Component //将这个类交给spring管理，方便后续的注入
public class JWTUtil {

    //必须带 ${} 才是“读配置文件”；@Value("字面量") 会把整串当普通字符串注入，
    //导致配置文件里的 jwt.secret 形同虚设，且密钥被硬编码进源码
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;


    //获取签名密钥
    private SecretKey getSecretKey(){
        byte[] decode = Decoders.BASE64.decode(secret); //将配置文件里的Base64转化为字节数组
        return Keys.hmacShaKeyFor(decode); //再将字节数组转化为算法所需要的密钥对象
    }

    //生成token
    public String createToken(Long userId, String userName, List<String> roles){
        //获取当前时间和令牌过期时间
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(userName)
                .claim("userId",userId)
                .claim("roles",roles)
                .expiration(expiryDate)
                .issuedAt(now)
                .signWith(getSecretKey())      //将配置文件里的密钥经过上面这个方法后改成签名加到里面
                .compact();                    //最后转成字符串返回
    }

    //定义一个解析token的方法
    public Claims parseToken(String token){
        return Jwts.parser()
                .verifyWith(getSecretKey())  //用同一个密钥签名来判断，如果不一样的话直接抛异常
                .build()
                .parseSignedClaims(token)
                .getPayload();   //获取解析后的数据体Claims
    }

    //获取token中的用户名
    public String getUserName(String token){
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    //获取字符串中的用户id
    public Long getUserId(String token){
        Claims claims = parseToken(token);
        return claims.get("userId",Long.class);
    }

    //令牌有效期（毫秒），登录响应里按契约换算成秒返回
    public long getExpirationMillis(){
        return expiration;
    }




}
