<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Today" active="dashboard">
    <h1>${f:day(today)}</h1>
    <ul class="totals">
        <li><strong>${fn:length(appointments)}</strong> visits today</li>
        <li><strong>${totals.Patient}</strong> patients</li>
        <li><strong>${totals.Doctor}</strong> doctors</li>
        <li><strong>${totals.Staff}</strong> staff</li>
        <li><strong>${totals.Equipment}</strong> devices</li>
    </ul>
    <div class="columns">
        <section>
            <h2>Today's visits</h2>
            <c:choose>
                <c:when test="${empty appointments}"><p class="empty">Nobody has booked for today.</p></c:when>
                <c:otherwise>
                    <ol class="rail">
                        <c:forEach items="${appointments}" var="a">
                            <li class="${fn:toLowerCase(a.status)}"><time>${f:time(a.startsAt)}</time>
                                <div><a href="patient?id=${a.patient.id}"><bdi><c:out value="${a.patient.name}"/></bdi></a> <span class="with">with <bdi><c:out value="${a.doctor.name}"/></bdi></span></div>
                                <m:status value="${a.status}"/></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
        <section>
            <h2>Visits, last and next 7 days</h2>
            <m:bars bars="${perDay}" none="No visits yet."/>
        </section>
    </div>
</m:page>
