<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Today" active="dashboard">
    <div class="head"><h1>${f:day(today)}</h1>
        <div class="actions change"><a class="button" href="patients"><m:icon name="plus"/>${f:t('Book a visit')}</a></div></div>
    <ul class="totals">
        <li><strong>${fn:length(visits)}</strong> ${f:t('visits today')}</li>
        <li><strong>${fn:length(operations)}</strong> ${f:t('operations today')}</li>
        <li><strong>${fn:length(waiting)}</strong> ${f:t('in the center now')}</li>
        <li><strong>${fn:length(requests)}</strong> ${f:t('operations need a time')}</li>
    </ul>
    <c:choose>
        <c:when test="${empty board.rows}"><p class="empty">${f:t('No doctor works today.')}</p></c:when>
        <c:otherwise>
            <m:board board="${board}" label="The doctors today" now="${now}"/>
            <ul class="key tone-2"><li><span class="piece"></span>${f:t('Booked')}</li><li><span class="piece waiting"></span>${f:t('In the center now')}</li><li><span class="piece done"></span>${f:t('Over')}</li></ul>
        </c:otherwise>
    </c:choose>
    <div class="columns">
        <div>
            <section class="card">
                <h2>${f:t('Waiting now')}</h2>
                <c:choose>
                    <c:when test="${empty waiting}"><p class="empty">${f:t('Nobody is waiting. Patients show here after you mark them as arrived.')}</p></c:when>
                    <c:otherwise>
                        <ol class="people">
                            <c:forEach items="${waiting}" var="a">
                                <li><m:mark name="${a.patient.name}" doctor="${a.doctor.id}"/>
                                    <div><a href="patient?id=${a.patient.id}"><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong></a> <span class="with"><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi> · ${f:t1('here since {0}', a.arrivedAt)}</span></div>
                                    <div class="end"><m:status value="${a.inside ? 'INSIDE' : 'WAITING'}"/>
                                        <c:if test="${a.waiting}"><form method="post" action="dashboard"><input type="hidden" name="action" value="undo"><input type="hidden" name="id" value="${a.id}"><button class="quiet small">${f:t('Not here')}</button></form></c:if></div></li>
                            </c:forEach>
                        </ol>
                    </c:otherwise>
                </c:choose>
            </section>
            <c:if test="${not empty requests}">
                <section class="card">
                    <h2>${f:t('Operations that need a time')}</h2>
                    <m:requests/>
                </section>
            </c:if>
        </div>
        <section class="card">
            <h2>${f:t('Still to come today')}</h2>
            <c:choose>
                <c:when test="${empty coming}"><p class="empty">${f:t('Nobody else is booked for today.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${coming}" var="a">
                            <li class="tone-${f:tone(a.doctor.id)}"><span class="when">${f:time(a.startsAt)}</span>
                                <div><a href="patient?id=${a.patient.id}"><strong><bdi><c:out value="${a.patient.name}"/></bdi></strong></a> <span class="with"><bdi><c:out value="${f:t(a.doctor.name)}"/></bdi></span></div>
                                <form method="post" action="dashboard" class="end"><input type="hidden" name="action" value="arrived"><input type="hidden" name="id" value="${a.id}"><button class="small"><m:icon name="check"/>${f:t('Arrived')}</button></form></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</m:page>
