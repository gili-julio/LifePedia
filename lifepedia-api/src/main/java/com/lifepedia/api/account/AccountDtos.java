package com.lifepedia.api.account;

import com.lifepedia.api.architecture.ArchitectureDtos.ArchitectureExport;
import com.lifepedia.api.finance.simulation.SimulatorDtos.SavedData;
import com.lifepedia.api.delivery.DeliveryDtos.DeliveriesExport;
import com.lifepedia.api.dev.DevDtos.ProjectExport;
import com.lifepedia.api.integration.IntegrationDtos.AccountExport;
import com.lifepedia.api.attendance.AttendanceDtos.CommitmentData;
import com.lifepedia.api.finance.EntryType;
import com.lifepedia.api.financing.FinancingDtos.FinancingData;
import com.lifepedia.api.financing.FinancingDtos.SimulationData;
import com.lifepedia.api.group.GroupMember;
import com.lifepedia.api.note.NoteDtos.NoteData;
import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsExport;
import com.lifepedia.api.planning.PlanItem;
import com.lifepedia.api.task.TaskDtos.LabelData;
import com.lifepedia.api.task.TaskDtos.TaskData;
import com.lifepedia.api.user.UserDtos.UserSummary;
import com.lifepedia.api.user.User;
import com.lifepedia.api.finance.wallet.WalletDtos.WalletData;
import com.lifepedia.api.price.PriceDtos.WatchData;
import com.lifepedia.api.contest.ContestDtos.ContestExport;
import com.lifepedia.api.school.SchoolDtos.EnrollmentExport;
import com.lifepedia.api.vehicle.VehicleDtos.VehicleData;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AccountDtos {

    /** Versão do arquivo exportado; mudou o formato? Crie {@code @4} e mantenha a importação das anteriores. */
    public static final String FORMAT = "lifepedia/account@16";
    /** Versões aceitas na importação ({@code @1}: sem tarefas; {@code @2}: sem frequência; {@code @3}: sem notas). */
    public static final Set<String> IMPORTABLE = Set.of("lifepedia/account@1", "lifepedia/account@2",
            "lifepedia/account@3", "lifepedia/account@4", "lifepedia/account@5", "lifepedia/account@6", "lifepedia/account@7",
            "lifepedia/account@8", "lifepedia/account@9", "lifepedia/account@10", "lifepedia/account@11",
            "lifepedia/account@12", "lifepedia/account@13", "lifepedia/account@14", "lifepedia/account@15", FORMAT);

    private AccountDtos() {
    }

    /** @param googleCredential ID token recente do Google, no lugar da senha em conta criada pelo Google */
    public record DeleteRequest(
            @Size(max = 200) String password,
            @Size(max = 4096) String googleCredential,
            @NotNull(message = "Digite EXCLUIR para confirmar.")
            @Pattern(regexp = "EXCLUIR", message = "Digite EXCLUIR para confirmar.") String confirmation) {
    }

    /** O que some com a conta. */
    public record DeletionPreview(long categories, long transactions, long recurring, long tasks, List<GroupImpact> groups) {
    }

    /**
     * @param deletesGroup era o último membro: o grupo é excluído
     * @param newAdmin     quem vira admin (nulo = ninguém muda)
     */
    public record GroupImpact(UUID id, String name, int otherMembers, boolean deletesGroup, UserSummary newAdmin,
                              long transactions, long recurring, long planItems) {
    }

    /**
     * Arquivo de exportação. Categorias, fixos, listas e etiquetas são ligados pelo {@code ref}; {@code groups} e
     * {@code commitments} (frequência, desde o {@code @3}), {@code notes} (desde o {@code @4}), {@code financings} e
     * {@code financingSimulations} (desde o {@code @5}), {@code architecture} (desde o {@code @6}), {@code devProjects} e
     * {@code integrations} (desde o {@code @7}; contas sem token), {@code financeSimulations} e {@code deliveries} (endereços e
     * entregas, desde o {@code @8}), {@code vehicles} (veículos com km, gastos, manutenção e documentos, desde o {@code @9}) e
     * {@code wallet} (cartões com ciclo e pagamentos e contas com saldo, desde o {@code @10}), {@code prices} (desde o {@code @11}),
     * as anotações do dia nos {@code devProjects} (desde o {@code @12}) e {@code school} (vínculos com matérias, notas,
     * links e nomes das avaliações, desde o {@code @13}) e {@code contests} (plano, simulados, respostas e discursivas
     * corrigidas, desde o {@code @14}) e {@code notifications} (preferências de notificação, desde o {@code @15}) são
     * só registro (não importam).
     *
     * @param profile ignorado na importação
     * @param tasks   tarefas pessoais (nulo no {@code @1}: a importação não mexe nas tarefas)
     */
    public record AccountData(
            @NotNull(message = "Arquivo sem versão.") String format,
            OffsetDateTime exportedAt,
            Profile profile,
            @NotNull(message = "Arquivo sem categorias.") @Size(max = 1_000, message = "Categorias demais no arquivo.")
            List<@NotNull @Valid CategoryData> categories,
            @NotNull(message = "Arquivo sem fixos.") @Size(max = 5_000, message = "Fixos demais no arquivo.")
            List<@NotNull @Valid RecurringData> recurring,
            @NotNull(message = "Arquivo sem lançamentos.") @Size(max = 200_000, message = "Lançamentos demais no arquivo.")
            List<@NotNull @Valid TransactionData> transactions,
            List<GroupData> groups,
            @Size(max = 500, message = "Listas demais no arquivo.") List<@NotNull @Valid LabelData> taskLists,
            @Size(max = 500, message = "Etiquetas demais no arquivo.") List<@NotNull @Valid LabelData> taskTags,
            @Size(max = 50_000, message = "Tarefas demais no arquivo.") List<@NotNull @Valid TaskData> tasks,
            List<CommitmentData> commitments,
            List<NoteData> notes,
            List<FinancingData> financings,
            List<SimulationData> financingSimulations,
            ArchitectureExport architecture,
            List<ProjectExport> devProjects,
            List<AccountExport> integrations,
            List<SavedData> financeSimulations,
            DeliveriesExport deliveries,
            List<VehicleData> vehicles,
            WalletData wallet,
            List<WatchData> prices,
            List<EnrollmentExport> school,
            ContestExport contests,
            SettingsExport notifications) {
    }

    /** @param preferences menu e módulos escondidos (desde o {@code @6}) e cartões do Início (desde o {@code @16}), só registro */
    public record Profile(String name, String username, String email, ProfilePreferences preferences) {
    }

    /** Preferências no arquivo, só registro: campo ausente ou nome desconhecido (de outra versão) não barram a importação. */
    public record ProfilePreferences(Boolean sidebarIcons, List<String> hiddenModules, HomeLayoutData homeLayout) {

        public static ProfilePreferences of(User user) {
            var layout = user.homeLayout();
            return new ProfilePreferences(user.isSidebarIcons(), user.hiddenModules().stream().map(Enum::name).toList(),
                    new HomeLayoutData(layout.order().stream().map(Enum::name).toList(),
                            layout.hidden().stream().map(Enum::name).toList(), layout.custom()));
        }
    }

    /** Cartões do Início no arquivo ({@code custom} opcional). */
    public record HomeLayoutData(List<String> order, List<String> hidden, Boolean custom) {
    }

    public record CategoryData(
            @NotBlank @Size(max = 64) String ref,
            @NotBlank(message = "Categoria sem nome.") @Size(max = 60) String name,
            @NotNull EntryType type,
            @NotNull @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Cor inválida.") String color) {
    }

    /** @param ref liga as tarefas ao fixo (nulo no {@code @1}) */
    public record RecurringData(
            @Size(max = 64) String ref,
            @NotBlank(message = "Fixo sem descrição.") @Size(max = 120) String description,
            @NotNull EntryType type,
            @NotBlank @Size(max = 64) String category,
            @NotNull @DecimalMin(value = "0.01", message = "Valor inválido.")
            @Digits(integer = 12, fraction = 2, message = "Valor inválido.") BigDecimal amount,
            @Min(1) @Max(31) Integer dayOfMonth,
            @NotNull YearMonth startMonth,
            YearMonth endMonth,
            Boolean active,
            @Size(max = 10000) String notes,
            @Size(max = 1_200) List<@NotNull @Valid AdjustmentData> adjustments) {
    }

    public record AdjustmentData(
            @NotNull YearMonth month,
            @NotNull @DecimalMin(value = "0.01", message = "Valor inválido.")
            @Digits(integer = 12, fraction = 2, message = "Valor inválido.") BigDecimal amount) {
    }

    public record TransactionData(
            @NotBlank(message = "Lançamento sem descrição.") @Size(max = 120) String description,
            @Size(max = 200) String originalDescription,
            @NotNull EntryType type,
            @NotBlank @Size(max = 64) String category,
            @NotNull @DecimalMin(value = "0.01", message = "Valor inválido.")
            @Digits(integer = 12, fraction = 2, message = "Valor inválido.") BigDecimal amount,
            @NotNull LocalDate date,
            @NotNull YearMonth month,
            @Size(max = 10000) String notes) {
    }

    /** Itens da pessoa num grupo, como estavam na exportação. */
    public record GroupData(String name, GroupMember.Role role, List<GroupTransactionData> transactions,
                            List<GroupRecurringData> recurring, List<PlanItemData> planItems) {
    }

    public record GroupTransactionData(String description, EntryType type, String category, BigDecimal amount,
                                       LocalDate date, YearMonth month, String notes, boolean synced) {
    }

    public record GroupRecurringData(String description, EntryType type, String category, BigDecimal amount,
                                     Integer dayOfMonth, YearMonth startMonth, YearMonth endMonth, boolean active,
                                     String notes, boolean synced) {
    }

    public record PlanItemData(String name, PlanItem.Kind kind, BigDecimal amount, YearMonth targetMonth,
                               int installments, boolean active, String notes, String url, LocalDate acquiredOn,
                               BigDecimal acquiredAmount) {
    }

    /** MERGE soma aos dados atuais; REPLACE apaga antes o financeiro pessoal (e as tarefas pessoais, se o arquivo tiver). */
    public enum ImportMode { MERGE, REPLACE }

    /** @param dryRun só calcula o resultado (prévia), sem gravar */
    public record ImportRequest(
            @NotNull(message = "Escolha como importar.") ImportMode mode,
            Boolean dryRun,
            @NotNull(message = "Envie o arquivo.") @Valid AccountData data) {

        public boolean dryRunOrFalse() {
            return Boolean.TRUE.equals(dryRun);
        }
    }

    /**
     * @param skipped         iguais a itens que já existem (só no MERGE)
     * @param removed         apagados antes (só no REPLACE)
     * @param syncedDetached  itens sincronizados em grupos que viraram cópia (REPLACE)
     */
    public record ImportResult(boolean applied, Counts created, Counts skipped, Counts removed, int categoriesReused,
                               int syncedDetached) {
    }

    /** @param taskLabels listas + etiquetas das tarefas */
    public record Counts(int categories, int transactions, int recurring, int adjustments, int tasks, int taskLabels) {

        static final Counts NONE = new Counts(0, 0, 0, 0, 0, 0);
    }
}
