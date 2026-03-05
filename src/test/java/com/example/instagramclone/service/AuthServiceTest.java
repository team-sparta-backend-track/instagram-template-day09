package com.example.instagramclone.service;

import com.example.instagramclone.domain.member.dto.request.LoginRequest;
import com.example.instagramclone.domain.member.dto.response.AuthTokens;
import com.example.instagramclone.domain.member.dto.response.LoginResponse;
import com.example.instagramclone.domain.member.entity.Member;
import com.example.instagramclone.exception.MemberErrorCode;
import com.example.instagramclone.exception.MemberException;
import com.example.instagramclone.repository.MemberRepository;
import com.example.instagramclone.security.jwt.JwtTokenProvider;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.BDDMockito;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    // 대역배우 캐스팅
    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;



    @Test
    @DisplayName("로그인 실패 - 존재하지 않는 회원")
    void login_fail_user_not_found() {

        // given
        LoginRequest request = new LoginRequest("heartping", "1234");

        // stubbing: 실제로 디비에 간 척 연기를 시키는 과정
        String loginId = request.username();
        given(memberRepository.findByUsername(loginId)).willReturn(Optional.empty());

        // when & then : 유저가 존재하지 않으면 MemberException이 발생해야 한다.
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(MemberErrorCode.INVALID_CREDENTIALS.getMessage());

        then(passwordEncoder).shouldHaveNoInteractions();

    }

    @Test
    @DisplayName("로그인 실패 - 비밀번호 불일치 시 없는 회원과 동일한 예외 반환")
    void login_fail_invalid_password() {
        // given: DB에 유저는 있지만, 입력한 비밀번호가 틀림
        LoginRequest request = new LoginRequest("test_user", "wrong_password");

        Member mockMember = Member.builder().username("test_user").password("encoded_correct_password").build();
        ReflectionTestUtils.setField(mockMember, "id", 1L);

        // 대역 배우 훈련 1: 유저 조회는 성공하게 만듦
        given(memberRepository.findByUsername(
                eq(request.username())))
                .willReturn(Optional.of(mockMember));

        // 대역 배우 훈련 2: 비밀번호 검사기(PasswordEncoder)는 무조건 false를 뱉게 만듦
        given(passwordEncoder.matches(eq(request.password()), eq(mockMember.getPassword())))
                .willReturn(false);

        // when & then: 예외가 터지는지 확인
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(MemberErrorCode.INVALID_CREDENTIALS.getMessage());
    }


    @Test
    @DisplayName("로그인 성공 - 토큰 페어 정상 발급")
    void login_success() {
        //given
        LoginRequest request = new LoginRequest("test_user", "correct_password");

        Member mockMember = Member.builder().username("test_user").password("encoded_correct_password").build();
        ReflectionTestUtils.setField(mockMember, "id", 1L);

        // 대역 배우 훈련 1: 유저 조회는 성공하게 만듦
        given(memberRepository.findByUsername(
                eq(request.username())))
                .willReturn(Optional.of(mockMember));

        // 대역 배우 훈련 2: 비밀번호 검사기(PasswordEncoder)는 true를 뱉게 만듦
        given(passwordEncoder.matches(eq(request.password()), eq(mockMember.getPassword())))
                .willReturn(true);

        // 대역 배우 훈련 3: 토큰 발급기(JwtTokenProvider)가 가짜 토큰을 뱉도록 훈련
        given(jwtTokenProvider.createAccessToken(eq(1L), anyString()))
                .willReturn("mock.access.token");
        given(jwtTokenProvider.createRefreshToken(eq(1L)))
                .willReturn("mock.refresh.token");


        //when
        LoginResponse response = authService.login(request);

        //then: 값 검증
        assertThat(response).isNotNull();
        assertThat(response.tokens().accessToken()).isEqualTo("mock.access.token");
        assertThat(response.tokens().refreshToken()).isEqualTo("mock.refresh.token");
        assertThat(response.user().id()).isEqualTo(mockMember.getId());
        assertThat(response.user().username()).isEqualTo(mockMember.getUsername());

        // 행동 검증
        then(jwtTokenProvider).should().createAccessToken(eq(1L), anyString());
        then(jwtTokenProvider).should().createRefreshToken(eq(1L));
    }

    @Test
    @DisplayName("로그인 성공 - 토큰 페어 정상 발급")
    void login_success2() {
        //given
        LoginRequest request = new LoginRequest("test_user@aaa.com", "correct_password");

        Member mockMember = Member.builder().email("test_user@aaa.com").password("encoded_correct_password").build();
        ReflectionTestUtils.setField(mockMember, "id", 1L);

        // 대역 배우 훈련 1: 유저 조회는 성공하게 만듦
        given(memberRepository.findByEmail(
                eq(request.username())))
                .willReturn(Optional.of(mockMember));

        // 대역 배우 훈련 2: 비밀번호 검사기(PasswordEncoder)는 무조건 false를 뱉게 만듦
        given(passwordEncoder.matches(eq(request.password()), eq(mockMember.getPassword())))
                .willReturn(true);

        // 대역 배우 훈련 3: 토큰 발급기(JwtTokenProvider)가 가짜 토큰을 뱉도록 훈련
        given(jwtTokenProvider.createAccessToken(eq(1L), anyString()))
                .willReturn("mock.access.token");
        given(jwtTokenProvider.createRefreshToken(eq(1L)))
                .willReturn("mock.refresh.token");


        //when
        LoginResponse response = authService.login(request);

        //then: 값 검증
        assertThat(response).isNotNull();
        assertThat(response.tokens().accessToken()).isEqualTo("mock.access.token");
        assertThat(response.tokens().refreshToken()).isEqualTo("mock.refresh.token");
        assertThat(response.user().id()).isEqualTo(mockMember.getId());
        assertThat(response.user().username()).isEqualTo(mockMember.getUsername());

        // 행동 검증
        then(jwtTokenProvider).should().createAccessToken(eq(1L), anyString());
        then(jwtTokenProvider).should().createRefreshToken(eq(1L));
    }

    @Test
    @DisplayName("로그인 성공 - 토큰 페어 정상 발급")
    void login_success3() {
        //given
        LoginRequest request = new LoginRequest("010-1234-1234", "correct_password");

        Member mockMember = Member.builder().phone("010-1234-1234").password("encoded_correct_password").build();
        ReflectionTestUtils.setField(mockMember, "id", 1L);

        // 대역 배우 훈련 1: 유저 조회는 성공하게 만듦
        given(memberRepository.findByPhone(
                eq(request.username())))
                .willReturn(Optional.of(mockMember));

        // 대역 배우 훈련 2: 비밀번호 검사기(PasswordEncoder)는 무조건 false를 뱉게 만듦
        given(passwordEncoder.matches(eq(request.password()), eq(mockMember.getPassword())))
                .willReturn(true);

        // 대역 배우 훈련 3: 토큰 발급기(JwtTokenProvider)가 가짜 토큰을 뱉도록 훈련
        given(jwtTokenProvider.createAccessToken(eq(1L), anyString()))
                .willReturn("mock.access.token");
        given(jwtTokenProvider.createRefreshToken(eq(1L)))
                .willReturn("mock.refresh.token");


        //when
        LoginResponse response = authService.login(request);

        //then: 값 검증
        assertThat(response).isNotNull();
        assertThat(response.tokens().accessToken()).isEqualTo("mock.access.token");
        assertThat(response.tokens().refreshToken()).isEqualTo("mock.refresh.token");
        assertThat(response.user().id()).isEqualTo(mockMember.getId());
        assertThat(response.user().username()).isEqualTo(mockMember.getUsername());

        // 행동 검증
        then(jwtTokenProvider).should().createAccessToken(eq(1L), anyString());
        then(jwtTokenProvider).should().createRefreshToken(eq(1L));
    }


}