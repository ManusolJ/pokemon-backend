package com.poketeambuilder.services.command;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.poketeambuilder.dtos.front.user.UserUpdateDto;
import com.poketeambuilder.dtos.front.user.PasswordChangeDto;
import com.poketeambuilder.dtos.front.admin.user.AdminUserUpdateDto;
import com.poketeambuilder.dtos.front.admin.user.BatchUserActionResultDto;

import com.poketeambuilder.entities.AppUser;

import com.poketeambuilder.infrastructure.exceptions.BadPasswordException;
import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;
import com.poketeambuilder.infrastructure.exceptions.InvalidOperationException;

import com.poketeambuilder.mappers.implementation.UserMapper;

import com.poketeambuilder.repositories.UserRepository;

import com.poketeambuilder.services.auth.EmailChangedEvent;
import com.poketeambuilder.services.auth.PasswordResetService;
import com.poketeambuilder.services.auth.RefreshTokenService;

import com.poketeambuilder.utils.enums.AuditAction;
import com.poketeambuilder.utils.enums.UserRole;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Account mutations, with the emphasis on the two rules that protect the instance from itself:
 * an administrator must not be able to remove the last account that can reach the admin panel,
 * and anything that changes credentials has to end the sessions carrying the old ones.
 */
@ExtendWith(MockitoExtension.class)
class UserCommandServiceTest {

    private static final long ADMIN_ID = 1L;
    private static final long USER_ID = 2L;

    @Mock private UserMapper userMapper;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TransactionTemplate transactionTemplate;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private PasswordResetService passwordResetService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private AuditLogCommandService auditLogCommandService;

    @InjectMocks private UserCommandService userCommandService;

    @Captor private ArgumentCaptor<String> auditDetails;

    private AppUser admin;
    private AppUser regularUser;

    @BeforeEach
    void setUp() {
        admin = user(ADMIN_ID, "oak", UserRole.ADMIN);
        regularUser = user(USER_ID, "ash", UserRole.USER);

        lenient().when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        lenient().when(userRepository.findById(USER_ID)).thenReturn(Optional.of(regularUser));
        lenient().when(userRepository.findByIdAndDeletedAtIsNull(USER_ID)).thenReturn(Optional.of(regularUser));
        lenient().when(userRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));
    }

    // --- last-administrator protection --------------------------------------------------

    @Test
    @DisplayName("The only administrator cannot be soft-deleted")
    void refusesToTombstoneTheLastAdmin() {
        onlyOneAdminRemains();

        assertThatThrownBy(() -> userCommandService.adminSoftDeleteUser(ADMIN_ID, "oak", ADMIN_ID))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("last administrator");

        assertThat(admin.getDeletedAt()).isNull();
        assertThat(admin.getEnabled()).isTrue();
    }

    @Test
    @DisplayName("The only administrator cannot be hard-deleted")
    void refusesToHardDeleteTheLastAdmin() {
        onlyOneAdminRemains();

        assertThatThrownBy(() -> userCommandService.adminHardDeleteUser(ADMIN_ID, "oak", ADMIN_ID))
                .isInstanceOf(InvalidOperationException.class);

        verify(userRepository, never()).delete(any(AppUser.class));
    }

    @Test
    @DisplayName("The only administrator cannot be demoted")
    void refusesToDemoteTheLastAdmin() {
        onlyOneAdminRemains();

        assertThatThrownBy(() -> userCommandService.adminUpdateUser(ADMIN_ID, "oak", ADMIN_ID, adminUpdate("USER", null)))
                .isInstanceOf(InvalidOperationException.class);

        verify(userMapper, never()).updateEntity(any(AdminUserUpdateDto.class), any());
    }

    @Test
    @DisplayName("The only administrator cannot be disabled")
    void refusesToDisableTheLastAdmin() {
        onlyOneAdminRemains();

        assertThatThrownBy(() -> userCommandService.adminUpdateUser(ADMIN_ID, "oak", ADMIN_ID, adminUpdate(null, false)))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    @DisplayName("With a second administrator in place, the first can be removed")
    void allowsRemovalWhenAnotherAdminExists() {
        when(userRepository.lockActiveByRole(UserRole.ADMIN)).thenReturn(List.of(admin, user(3L, "elm", UserRole.ADMIN)));

        assertThatCode(() -> userCommandService.adminSoftDeleteUser(ADMIN_ID, "oak", ADMIN_ID)).doesNotThrowAnyException();

        assertThat(admin.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("The guard applies to administrators only, never to ordinary accounts")
    void ordinaryAccountsAreUnaffectedByTheGuard() {
        onlyOneAdminRemains();

        assertThatCode(() -> userCommandService.adminSoftDeleteUser(ADMIN_ID, "oak", USER_ID)).doesNotThrowAnyException();

        assertThat(regularUser.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("An already-disabled administrator doesn't count towards the last-admin check")
    void disabledAdminIsNotTreatedAsTheLastOne() {
        admin.setEnabled(false);
        onlyOneAdminRemains();

        assertThatCode(() -> userCommandService.adminSoftDeleteUser(ADMIN_ID, "oak", ADMIN_ID)).doesNotThrowAnyException();
    }

    // --- credential changes end sessions --------------------------------------------------

    @Test
    @DisplayName("Changing a password revokes every refresh token the account holds")
    void passwordChangeRevokesSessions() {
        when(passwordEncoder.matches("current", "hashed")).thenReturn(true);
        when(passwordEncoder.encode("brand-new")).thenReturn("new-hash");

        userCommandService.changePassword(USER_ID, passwordChange("current", "brand-new"));

        assertThat(regularUser.getPassword()).isEqualTo("new-hash");
        verify(refreshTokenService).revokeAllForUser(USER_ID);
        verify(auditLogCommandService).log(eq(USER_ID), eq("ash"), eq(AuditAction.USER_PASSWORD_CHANGE),
                eq("User"), eq(String.valueOf(USER_ID)));
    }

    @Test
    @DisplayName("A wrong current password changes nothing and ends no sessions")
    void wrongCurrentPasswordIsRejected() {
        when(passwordEncoder.matches("guess", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userCommandService.changePassword(USER_ID, passwordChange("guess", "brand-new")))
                .isInstanceOf(BadPasswordException.class);

        assertThat(regularUser.getPassword()).isEqualTo("hashed");
        verify(refreshTokenService, never()).revokeAllForUser(anyLong());
    }

    @Test
    @DisplayName("Renaming an account revokes its sessions, since their username claim is now stale")
    void usernameChangeRevokesSessions() {
        givenCorrectCurrentPassword();

        userCommandService.updateProfile(USER_ID, profileUpdate("misty", null));

        verify(refreshTokenService).revokeAllForUser(USER_ID);
    }

    @Test
    @DisplayName("Changing the e-mail ends every session, voids reset links and notifies the old address")
    void emailChangeRevokesSessionsAndNotifiesOldAddress() {
        givenCorrectCurrentPassword();

        userCommandService.updateProfile(USER_ID, profileUpdate(null, "new@address.test"));

        verify(refreshTokenService).revokeAllForUser(USER_ID);
        verify(passwordResetService).invalidateOutstandingLinks(USER_ID);
        verify(eventPublisher).publishEvent(new EmailChangedEvent("ash", "ash@test.local", false));
    }

    @Test
    @DisplayName("A profile change with the wrong current password is refused before anything is written")
    void profileChangeRequiresTheCurrentPassword() {
        when(passwordEncoder.matches("current", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userCommandService.updateProfile(USER_ID, profileUpdate(null, "attacker@evil.test")))
                .isInstanceOf(BadPasswordException.class);

        verify(userMapper, never()).updateEntity(any(UserUpdateDto.class), any());
        verify(userRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Re-submitting the current e-mail in another case is not a change")
    void sameEmailInAnotherCaseIsNotAChange() {
        givenCorrectCurrentPassword();

        userCommandService.updateProfile(USER_ID, profileUpdate(null, "ASH@test.local"));

        verify(refreshTokenService, never()).revokeAllForUser(anyLong());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("Submitting the same username is not a rename")
    void unchangedUsernameIsNotARename() {
        givenCorrectCurrentPassword();

        userCommandService.updateProfile(USER_ID, profileUpdate("ash", null));

        verify(refreshTokenService, never()).revokeAllForUser(anyLong());
    }

    @Test
    @DisplayName("A new username with an @ or a space is refused before anything is written")
    void newUsernameMustUseAllowedCharacters() {
        givenCorrectCurrentPassword();

        for (String invalid : List.of("ash@kanto", " ash", "ash ketchum", "ash​")) {
            assertThatThrownBy(() -> userCommandService.updateProfile(USER_ID, profileUpdate(invalid, null)))
                    .isInstanceOf(InvalidInputException.class);
        }

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("A username from before the rule can be re-submitted unchanged with an email change")
    void legacyUsernameIsNotRevalidated() {
        regularUser.setUsername("ash@kanto");
        givenCorrectCurrentPassword();

        userCommandService.updateProfile(USER_ID, profileUpdate("ash@kanto", "new@address.test"));

        verify(userRepository).save(regularUser);
    }

    @Test
    @DisplayName("An admin can't give a user a username with disallowed characters")
    void adminRenameMustUseAllowedCharacters() {
        AdminUserUpdateDto dto = adminUpdate(null, null);
        ReflectionTestUtils.setField(dto, "newUsername", "misty@cerulean");

        assertThatThrownBy(() -> userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, dto))
                .isInstanceOf(InvalidInputException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Tombstoning disables the account, stamps it, and ends its sessions")
    void tombstoneDisablesStampsAndRevokes() {
        userCommandService.softDeleteAccount(USER_ID);

        assertThat(regularUser.getEnabled()).isFalse();
        assertThat(regularUser.getDeletedAt()).isNotNull();
        verify(refreshTokenService).revokeAllForUser(USER_ID);
    }

    // --- admin edits -----------------------------------------------------------------------

    @Test
    @DisplayName("Disabling an account through the admin edit actually clears the enabled flag")
    void adminDisableIsPersisted() {
        applyAdminUpdateForReal();

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, adminUpdate(null, false));

        assertThat(regularUser.getEnabled()).isFalse();
    }

    @Test
    @DisplayName("An admin edit is recorded under the admin's id, not the edited user's")
    void adminEditRecordsTheAdminAsActor() {
        applyAdminUpdateForReal();

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, adminUpdate(null, false));

        verify(auditLogCommandService).log(eq(ADMIN_ID), eq("oak"), eq(AuditAction.ADMIN_USER_UPDATE),
                eq("User"), eq(String.valueOf(USER_ID)));
    }

    @Test
    @DisplayName("Disabling an account ends its sessions, so the refresh token cannot outlive it")
    void adminDisableRevokesSessions() {
        applyAdminUpdateForReal();

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, adminUpdate(null, false));

        verify(refreshTokenService).revokeAllForUser(USER_ID);
    }

    @Test
    @DisplayName("Changing a role ends the sessions still carrying the old one")
    void adminRoleChangeRevokesSessions() {
        applyAdminUpdateForReal();

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, adminUpdate("ADMIN", null));

        verify(refreshTokenService).revokeAllForUser(USER_ID);
    }

    @Test
    @DisplayName("An edit that changes nothing security-relevant leaves sessions and reset links alone")
    void adminUnrelatedEditKeepsSessions() {
        applyAdminUpdateForReal();

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, adminUpdate(null, null));

        verify(refreshTokenService, never()).revokeAllForUser(anyLong());
        verify(passwordResetService, never()).invalidateOutstandingLinks(anyLong());
    }

    @Test
    @DisplayName("An admin e-mail change ends sessions, voids reset links and tells the old address who changed it")
    void adminEmailChangeIsSecurityRelevant() {
        applyAdminUpdateForReal();
        AdminUserUpdateDto dto = adminUpdate(null, null);
        ReflectionTestUtils.setField(dto, "newEmail", "new@address.test");

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, dto);

        assertThat(regularUser.getEmail()).isEqualTo("new@address.test");
        verify(refreshTokenService).revokeAllForUser(USER_ID);
        verify(passwordResetService).invalidateOutstandingLinks(USER_ID);
        verify(eventPublisher).publishEvent(new EmailChangedEvent("ash", "ash@test.local", true));
    }

    @Test
    @DisplayName("An admin re-submitting the current e-mail in another case changes nothing")
    void adminSameEmailInAnotherCaseIsNotAChange() {
        applyAdminUpdateForReal();
        AdminUserUpdateDto dto = adminUpdate(null, null);
        ReflectionTestUtils.setField(dto, "newEmail", "ASH@test.local");

        userCommandService.adminUpdateUser(ADMIN_ID, "oak", USER_ID, dto);

        verify(refreshTokenService, never()).revokeAllForUser(anyLong());
        verify(passwordResetService, never()).invalidateOutstandingLinks(anyLong());
        verify(eventPublisher, never()).publishEvent(any());
    }

    // --- batch isolation -------------------------------------------------------------------

    @Test
    @DisplayName("Each id in a batch runs in its own transaction, so one failure doesn't sink the rest")
    void batchIsolatesFailuresPerItem() {
        runTransactionsInline();
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        userCommandService.adminBatchSoftDelete(ADMIN_ID, "oak", List.of(USER_ID, 99L, USER_ID));

        verify(transactionTemplate, times(3)).executeWithoutResult(any());
        assertThat(regularUser.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("A batch reports each id's outcome instead of claiming every one succeeded")
    void batchReportsPerIdOutcome() {
        runTransactionsInline();
        onlyOneAdminRemains();
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        when(userRepository.findById(7L)).thenThrow(new IllegalStateException("boom"));

        BatchUserActionResultDto result = userCommandService.adminBatchSoftDelete(ADMIN_ID, "oak", List.of(USER_ID, 99L, ADMIN_ID, 7L));

        assertThat(result.succeeded()).containsExactly(USER_ID);
        assertThat(result.skipped()).containsExactly(99L, ADMIN_ID);
        assertThat(result.failed()).containsExactly(7L);

        verify(auditLogCommandService).log(eq(ADMIN_ID), eq("oak"), eq(AuditAction.ADMIN_BATCH_SOFT_DELETE),
                eq("User"), isNull(), auditDetails.capture());
        assertThat(auditDetails.getValue()).contains("succeeded [2]").contains("skipped [99, 1]").contains("failed [7]");
    }

    @Test
    @DisplayName("A batch records its ids in details, not in the 50-character entity_id column")
    void batchAuditKeepsIdsOutOfTheReferenceColumn() {
        runTransactionsInline();
        List<Long> ids = java.util.stream.LongStream.rangeClosed(1, 100).boxed().toList();

        userCommandService.adminBatchHardDelete(ADMIN_ID, "oak", ids);

        verify(auditLogCommandService).log(eq(ADMIN_ID), eq("oak"), eq(AuditAction.ADMIN_BATCH_HARD_DELETE),
                eq("User"), isNull(), auditDetails.capture());
        assertThat(auditDetails.getValue()).contains("100 user id(s)");
    }

    // --- helpers ---------------------------------------------------------------------------

    /**
     * Makes the mapper mock behave like the real generated one for the fields under test. The
     * service delegates the write to MapStruct, so a no-op mock would let a regression in the
     * mapping pass unnoticed here.
     */
    private void applyAdminUpdateForReal() {
        doAnswer(call -> {
            AdminUserUpdateDto dto = call.getArgument(0);
            AppUser target = call.getArgument(1);
            if (dto.getEnabled() != null) {
                target.setEnabled(dto.getEnabled());
            }
            if (dto.getNewRole() != null) {
                target.setRole(UserRole.valueOf(dto.getNewRole()));
            }
            if (dto.getNewEmail() != null) {
                target.setEmail(dto.getNewEmail());
            }
            return null;
        }).when(userMapper).updateEntity(any(AdminUserUpdateDto.class), any(AppUser.class));
    }

    /**
     * States that a single administrator is left. Lenient because two of the callers assert the
     * opposite of the usual case: that the guard returns before it ever counts, so the stub is
     * meant to go unused there.
     */
    private void onlyOneAdminRemains() {
        lenient().when(userRepository.lockActiveByRole(UserRole.ADMIN)).thenReturn(List.of(admin));
    }

    private void givenCorrectCurrentPassword() {
        when(passwordEncoder.matches("current", "hashed")).thenReturn(true);
    }

    @SuppressWarnings("unchecked")
    private void runTransactionsInline() {
        doAnswer(call -> {
            ((Consumer<TransactionStatus>) call.getArgument(0)).accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    private AppUser user(long id, String username, UserRole role) {
        return AppUser.builder()
                .id(id)
                .username(username)
                .email(username + "@test.local")
                .password("hashed")
                .role(role)
                .enabled(true)
                .build();
    }

    private AdminUserUpdateDto adminUpdate(String newRole, Boolean enabled) {
        AdminUserUpdateDto dto = new AdminUserUpdateDto();
        ReflectionTestUtils.setField(dto, "newRole", newRole);
        ReflectionTestUtils.setField(dto, "enabled", enabled);
        return dto;
    }

    private UserUpdateDto profileUpdate(String newUsername, String newEmail) {
        UserUpdateDto dto = new UserUpdateDto();
        ReflectionTestUtils.setField(dto, "currentPassword", "current");
        ReflectionTestUtils.setField(dto, "newUsername", newUsername);
        ReflectionTestUtils.setField(dto, "newEmail", newEmail);
        return dto;
    }

    private PasswordChangeDto passwordChange(String current, String replacement) {
        PasswordChangeDto dto = new PasswordChangeDto();
        ReflectionTestUtils.setField(dto, "currentPassword", current);
        ReflectionTestUtils.setField(dto, "newPassword", replacement);
        return dto;
    }
}
