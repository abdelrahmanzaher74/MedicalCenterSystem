<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Appointments" active="appointments">
    <h1>Appointments</h1>
    <c:choose>
        <c:when test="${not empty patient}">
            <section class="card" id="book">
                <h2>Book for <bdi><c:out value="${patient.name}"/></bdi></h2>
                <m:booking page="appointments" patientId="${patient.id}"/>
            </section>
        </c:when>
        <c:otherwise><p>To book a visit, <a href="patients">find the patient</a> and choose Book.</p></c:otherwise>
    </c:choose>
    <form method="get" action="appointments" class="day-picker" data-autosubmit>
        <a class="button quiet" href="appointments?day=${f:plusDays(day, -1)}">Previous day</a>
        <label><span class="hidden">Day</span><input type="date" name="day" value="${day}" required></label>
        <a class="button quiet" href="appointments?day=${f:plusDays(day, 1)}">Next day</a>
        <button class="quiet no-script">Show</button>
    </form>
    <h2>${f:day(day)}</h2>
    <c:choose>
        <c:when test="${empty appointments}"><p class="empty">No appointments on this day.</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>Time</th><th>Patient</th><th>Doctor</th><th>Service</th><th>Payment</th><th>Status</th><th><span class="hidden">Actions</span></th></tr></thead>
                <tbody>
                <c:forEach items="${appointments}" var="a">
                    <tr>
                        <td data-label="Time">${f:time(a.startsAt)}</td>
                        <td data-label="Patient"><a href="patient?id=${a.patient.id}"><bdi><c:out value="${a.patient.name}"/></bdi></a></td>
                        <td data-label="Doctor"><bdi><c:out value="${a.doctor.name}"/></bdi></td>
                        <td data-label="Service"><c:out value="${empty a.service ? 'Visit' : a.service.name}"/></td>
                        <td data-label="Payment"><c:out value="${a.method.name}"/></td>
                        <td data-label="Status"><m:status value="${a.status}"/></td>
                        <td><c:if test="${a.status eq 'BOOKED'}">
                            <form method="post" action="appointments" data-confirm="Cancel this appointment?">
                                <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${a.id}"><input type="hidden" name="day" value="${day}">
                                <button class="quiet danger">Cancel</button>
                            </form></c:if></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
