import { InvalidTokenError, jwtDecode } from "jwt-decode";

class TokenService {
    getLocalRefreshToken() {
        const user = JSON.parse(localStorage.getItem("user"));
        return user?.refreshToken;
    }

    // getLocalAccessToken() {
    //     const user = JSON.parse(localStorage.getItem("user"));
    //     return user?.token;
    // }

    getLocalAccessToken() {
        try {
            const jwt = JSON.parse(localStorage.getItem("jwt"));
            return jwt ? jwt : null;
        } catch (error) {
            if (!(error instanceof SyntaxError)) throw error;
            this.removeUser();
            return null;
        }
    }

    getAccessTokenClaims(jwt) {
        if (!jwt) return null;

        try {
            const claims = jwtDecode(jwt);
            if (!claims || typeof claims !== "object" || Array.isArray(claims)) {
                this.removeUser();
                return null;
            }
            return claims;
        } catch (error) {
            if (!(error instanceof InvalidTokenError)) throw error;
            this.removeUser();
            return null;
        }
    }

    updateLocalAccessToken(token) {
        window.localStorage.setItem("jwt", JSON.stringify(token));
    }

    // updateLocalAccessToken(token) {
    //     let user = JSON.parse(localStorage.getItem("user"));
    //     user.token = token;
    //     window.localStorage.setItem("user", JSON.stringify(user));
    // }

    getUser() {
        return JSON.parse(localStorage.getItem("user"));
    }

    setUser(user) {
        window.localStorage.setItem("user", JSON.stringify(user));
    }

    removeUser() {
        window.localStorage.removeItem("user");
        window.localStorage.removeItem("jwt");
    }

}
const tokenService = new TokenService();

export default tokenService;