package com.interviewroadmap.identity.model.response;

public record CsrfTokenResponse(String token, String headerName, String parameterName) {}
