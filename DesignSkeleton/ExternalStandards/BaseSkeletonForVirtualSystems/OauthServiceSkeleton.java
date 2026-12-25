package BaseSkeletonForVirtualSystems;
import java.util.*;
import java.time.*;

public class OauthServiceSkeleton {

    enum WorkflowStatus {
        IN_PROGRESS, COMPLETED, FAILED, EXPIRED
    }

    enum ChallengeType {
        SMS_OTP, PIN, PASSWORD, KYC, DEBIT_CARD, PAN_CARD, DEVICE_BINDING
    }

    enum ChallengeStatus {
        PENDING, VERIFIED, FAILED, EXPIRED
    }

    enum Scope {
        LOGIN, TXN
    }

    enum TokenStatus {
        ACTIVE, REVOKED, CONSUMED, EXPIRED
    }

    // ========================================================
    // 2. INTERFACES
    // ========================================================

    // Workflow orchestration
    interface IWorkflowService {
        WorkflowResult initiate(WorkflowInitiateRequest workflowInitiateRequest);
        WorkflowResult execute(WorkflowExecuteRequest workflowExecuteRequest);
    }

    // Challenge factory / orchestrator
    interface IChallengeFactory {
        IChallengeHandler getHandler(ChallengeType challengeType);
    }

    // Challenge strategy
    interface IChallengeHandler {
        ChallengeType getType();
        boolean validationCurrentChallenge(WorkflowRequest workflowRequest);
        ChallengeResponse executeNextChallenge(WorkflowRequest workflowRequest);
        //OTP, KYC, PIN, PASSWORD, DebitCard, Wallet
    }

    // State machine-challengerService
    interface IWorkflowStateMachine {
        ChallengeType initialize(WorkflowRequest workflowRequest);
        ChallengeType getNextChallenge(WorkflowRequest workflowRequest);
    }

    // Authorization code
    interface IAuthorizationCodeService {
        String generateAuthorizationCode(WorkflowRequest workflowRequest); //Response AuthCOde
    }

    // Token lifecycle
    interface ITokenService {
        Token exchangeAuthorizationCode(AuthorizationCodeRequest authorizationCodeRequest);
        Token generateToken(String accessToken, Scope scope);
        TokenInfo getTokenInfo(String token);
        void revokeToken(Token token);
    }

    // Client configuration
    interface IClientService {
        ClientMapping getClient(String clientId);
    }

    // User profile
    interface IUserProfileService {
        UserProfile getUserProfile(String accessToken);
    }

    // JWT operations
    interface IJwtService {
        String generateJwt(Token token);
        TokenInfo parseAndValidateJwt(String jwt);
    }


//----------------Repositories---------------------------------------------------------------

    interface IClientRepository {
        ClientMapping findByClientId(String clientId);
        void save(ClientMapping client);
    }

    interface IWorkflowRepository {
        WorkflowRequest findById(String workflowId);
        void save(WorkflowRequest workflowRequest);
    }

    interface IChallengeRepository {
        ChallengeResponse findById(String challengeId);
        void save(ChallengeResponse challengeResponse);
    }

    interface IAuthorizationCodeRepository {
        void save(AuthorizationCodeRequest code);
        AuthorizationCodeRequest findByHash(String codeHash);
    }

    interface ITokenRepository {
        void save(Token token);
        Token findByJti(String jti);
        boolean revoke(String jti);
    }

    interface IUserProfileRepository {
        UserProfile findByUserId(String userId);
        void save(UserProfile profile);
    }


    // ========================================================
    // 3. DOMAIN MODELS
    // ========================================================

    static class WorkflowRequest {
        String workflowId;
        String clientId;
        String userId;
        String State; //later will be used as sessionIs
        WorkflowStatus status;
        ChallengeResponse currentChallengeResponse;
        Instant expiresAt;
    }

    static class ChallengeResponse {
        String workflowId;
        ChallengeType challengeType;
        ChallengeStatus status;
        int attemptCount;
        Instant expiresAt;
    }

    static class ClientMapping {
        String clientId;
        String clientSecret;
        String redirectUri;
        List<ChallengeType> allowedChallenges;
        long accessTokenTTL;
        long authCodeTTL;
        boolean active;
        int maxLoginAttempts;
        int userBlockingTime;
        List<Scope> allowedScopes;
        int maxOTPAttempt;

    }


    static class WorkflowInitiateRequest {
        String requestId;
        Map<String, String> requestDetails;
    }

    static class WorkflowExecuteRequest {
        String requestId;
        String workflowId;
        Map<String, String> requestDetails;

    }

    static class WorkflowResult {
        WorkflowStatus status;
        ChallengeResponse nextChallengeResponse;
        String CompiledRedirectUrl; // either next challenge or redirectURL with AuthCode and state
        String message;

    }

    static class AuthorizationCodeRequest {
        String workflowId;
        String clientId;
        String userId;
        String redirectUri;
        Instant expiresAt;
    }

    static class Token {
        String jti;
        String userId;
        String clientId;
        Scope scope;
        Instant expiresAt;
        String AccessTokenJWT;
        TokenStatus tokenStatus;
    }

    static class TokenInfo {
        String jti;
        String userId;
        String clientId;
        Scope scope;
        Instant expiresAt;
    }

    static class UserProfile {
        String userId;
        String name;
        String email;
        String kycDetails;
        String Address;
        String nominee;

    }

}


