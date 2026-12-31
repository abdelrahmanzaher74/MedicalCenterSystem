<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Appointments" active="appointments">
    <div class="head"><div><h1>${f:t('Appointments')}</h1><p>${f:day(day)}</p></div><m:dayPicker page="appointments"/></div>
    <c:choose>
        <c:when test="${not empty patient}">
            <section class="card" id="book">
                <h2>${f:t('Book for')}&#32;<bdi><c:out value="${patient.name}"/></bdi></h2>
                <m:booking page="appointments" patientId="${patient.id}"/>
            </section>
        </c:when>
        <c:otherwise><p class="change">${f:t('To book a visit, find the patient and choose Book.')}&#32;<a href="patients">${f:t('Find a patient')}</a></p></c:otherwise>
    </c:choose>
    <c:choose>
        <c:when test="${empty appointments}"><p class="empty">${f:t('No appointments on this day.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Time')}</th><th>${f:t('Patient')}</th><th>${f:t('Doctor')}</th><th>${f:t('Service')}</th><th>${f:t('Payment')}</th><th>${f:t('Status')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
                <tbody>
                <c:forEach items="${appointments}" var="a">
                    <tr>
                        <td data-label="${f:t('Time')}">${f:time(a.startsAt)}</td>
                        <td data-label="${f:t('Patient')}"><a href="patient?id=${a.patient.id}"><bdi><c:out value="${a.patient.name}"/></bdi></a></td>
                        <td data-label="${f:t('Doctor')}"><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi></td>
                        <td data-label="${f:t('Service')}"><c:out value="${empty a.service ? f:t('Visit') : f:t(a.service.name)}"/></td>
                        <td data-label="${f:t('Payment')}"><c:out value="${f:t(a.method.name)}"/></td>
                        <td data-label="${f:t('Status')}"><m:status value="${a.inside ? 'INSIDE' : a.waiting ? 'WAITING' : a.status}"/></td>
                        <td><c:if test="${a.status eq 'BOOKED' and not a.inside}">
                            <form method="post" action="appointments" class="row-actions" data-confirm="${f:t('Cancel this appointment?')}">
                                <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${a.id}"><input type="hidden" name="day" value="${day}">
                                <button class="quiet danger">${f:t('Cancel')}</button>
                            </form></c:if></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</m:page>
