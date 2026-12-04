package com.autoiot.common;

public interface ResultCode {

    int SUCCESS = 200;
    int FAIL = 500;
    int PARAM_ERROR = 400;
    int UNAUTHORIZED = 401;
    int FORBIDDEN = 403;
    int NOT_FOUND = 404;

    int LOGIN_FAIL = 1001;
    int USER_EXISTS = 1002;
    int USER_DISABLED = 1003;
}
