package com.autolos.iam.service;

import com.autolos.iam.domain.SigningMagicLinkDocument;
import com.autolos.iam.domain.UserAccountDocument;

public interface JwtTokenProvider {

    String mintStaffAccessToken(UserAccountDocument accountDocument);
    String mintBorrowerSigningToken(SigningMagicLinkDocument link);

    long getAccessTokenTtlSeconds();
    long getBorrowerSignTtlSeconds();

}
