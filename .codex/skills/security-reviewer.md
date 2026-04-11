# Skill: Security Reviewer

Use this skill when working on authentication, authorization, secrets handling, or request protection.

## Files To Inspect First

- `src/main/java/com/pranav/incidentmanager/config/SecurityConfig.java`
- `src/main/java/com/pranav/incidentmanager/security/JwtAuthenticationFilter.java`
- `src/main/java/com/pranav/incidentmanager/security/JwtUtil.java`
- `src/main/java/com/pranav/incidentmanager/service/CustomUserDetailsService.java`
- `src/main/resources/application.yaml`

## Review Checklist

- verify which endpoints are public versus authenticated
- compare method security annotations with service-layer role checks
- confirm JWT parsing and authority extraction still match the role model
- avoid documenting or spreading raw credentials
- call out restart-sensitive token behavior caused by in-memory key generation

## Preferred Improvements

- move secrets to environment variables
- make JWT signing configuration stable across restarts
- tighten public registration behavior if requirements demand it
