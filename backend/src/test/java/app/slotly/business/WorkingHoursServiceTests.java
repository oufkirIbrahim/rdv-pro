package app.slotly.business;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import app.slotly.shared.ConflictException;

/** Test unitaire : ni Spring ni base de données, les repositories sont simulés par Mockito. */
@ExtendWith(MockitoExtension.class)
class WorkingHoursServiceTests {

    @Mock
    WorkingHoursRepository workingHours;

    @Mock
    StaffRepository staffMembers;

    @InjectMocks
    WorkingHoursService service;

    UUID businessId = UUID.randomUUID();
    UUID staffId = UUID.randomUUID();
    Staff staff;
    WorkingHours morning;

    @BeforeEach
    void setUp() {
        staff = new Staff(new Business("Salon", "salon"), "Alice");
        staff.setId(staffId);
        morning = new WorkingHours(staff, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        morning.setId(UUID.randomUUID());
        when(staffMembers.findByIdAndBusinessId(staffId, businessId)).thenReturn(Optional.of(staff));
        when(workingHours.findByStaffIdAndDayOfWeek(staffId, DayOfWeek.MONDAY)).thenReturn(List.of(morning));
    }

    @Test
    void refuseUnePlageQuiChevauche() {
        assertThatThrownBy(() -> service.create(businessId, staffId, monday(11, 14)))
                .isInstanceOf(ConflictException.class);

        verify(workingHours, never()).save(any());
    }

    @Test
    void accepteUnePlageQuiCommenceQuandLAutreFinit() {
        when(workingHours.save(any())).thenAnswer(call -> call.getArgument(0));

        WorkingHoursResponse created = service.create(businessId, staffId, monday(12, 14));

        assertThat(created.startTime()).isEqualTo(LocalTime.of(12, 0));
    }

    @Test
    void modifierUnePlageNeLaCompareraPasAvecElleMeme() {
        when(workingHours.findByIdAndStaffId(morning.getId(), staffId)).thenReturn(Optional.of(morning));

        service.update(businessId, staffId, morning.getId(), monday(10, 13));

        assertThat(morning.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(morning.getEndTime()).isEqualTo(LocalTime.of(13, 0));
    }

    private static WorkingHoursRequest monday(int startHour, int endHour) {
        return new WorkingHoursRequest(DayOfWeek.MONDAY, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }
}
