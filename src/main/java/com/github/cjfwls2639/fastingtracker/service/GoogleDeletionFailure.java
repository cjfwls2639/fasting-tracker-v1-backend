package com.github.cjfwls2639.fastingtracker.service;

// 토큰, 이메일, Google sub는 오류에 포함하지 않는다.
public class GoogleDeletionFailure extends RuntimeException {
    public enum Code { TOKEN_INVALID, TOKEN_STALE, REQUEST_MISMATCH, ACCOUNT_MISMATCH }

    private final Code code;

    public GoogleDeletionFailure(Code code) {
        super(code.name());
        this.code = code;
    }

    public Code code() {
        return code;
    }

    static void checkClaims(long now, long issued, long expires, String expectedNonce, Object nonce) {
        if (issued < now - 300 || issued > now + 30 || expires <= now) {
            throw new GoogleDeletionFailure(Code.TOKEN_STALE);
        }
        if (expectedNonce != null && !expectedNonce.equals(nonce)) {
            throw new GoogleDeletionFailure(Code.REQUEST_MISMATCH);
        }
    }
}
