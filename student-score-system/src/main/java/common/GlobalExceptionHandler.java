package com.student.studentscoresystem.common;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import jakarta.servlet.http.HttpServletRequest;


@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);


    /**
     * 上传文件超出 Spring multipart 上限
     *
     * 单独处理，避免被兜底异常转成「请求处理失败」，
     * 让前端能提示具体原因。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<String> handleMaxUploadSize(
            MaxUploadSizeExceededException e,
            HttpServletRequest request
    ) {

        log.warn(
                "上传文件超出大小限制: {} {}",
                request.getMethod(),
                request.getRequestURI()
        );

        return Result.error(
                "文件大小超出限制，请上传 20MB 以内的文件"
        );
    }


    @ExceptionHandler(Exception.class)
    public Result<String> handleException(
            Exception e,
            HttpServletRequest request
    ){

        // 对外提示保持不变，只把真实异常（如数据库连接/认证失败）记入服务端日志，便于排查
        log.error("请求处理异常: {} {}", request.getMethod(), request.getRequestURI(), e);

        // 登录接口统一错误响应，避免暴露用户是否存在、数据库或 Java 异常细节。
        if ("/login".equals(request.getRequestURI())) {
            return Result.fail("用户名或密码错误");
        }


        return Result.error(
                "请求处理失败"
        );

    }

}
