package com.autoiot.common;

public interface ResultCode {

    int SUCCESS = 200;
    int FAIL = 500;
    int PARAM_ERROR = 400;
    int UNAUTHORIZED = 401;
    int FORBIDDEN = 403;
    int NOT_FOUND = 404;
    int CONFLICT = 409;
    int TOO_MANY_REQUESTS = 429;

    int LOGIN_FAIL = 1001;
    int USER_EXISTS = 1002;
    int USER_DISABLED = 1003;
    int LOGIN_RATE_LIMITED = 1004;

    int PROJECT_NOT_FOUND = 2001;
    int PROJECT_NAME_LOCKED = 2002;
    int PROJECT_HAS_REFERENCES = 2003;

    int DICT_NOT_FOUND = 2501;

    int DEVICE_TYPE_NOT_FOUND = 3001;
    int DEVICE_TYPE_IN_USE = 3002;
    int DEVICE_SN_GENERATE_FAILED = 3003;
    int DEVICE_MAC_EXISTS = 3004;
    int DEVICE_IMMUTABLE_FIELD = 3005;
    int DEVICE_OUT_OF_SCOPE = 3006;
    int DEVICE_HAS_BANDWIDTH = 3007;
}
