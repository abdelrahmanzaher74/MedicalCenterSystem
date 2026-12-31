<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- A day as a table: a row for each room or doctor, a column for each half hour. --%>
<%@ attribute name="board" required="true" type="com.medical.service.Board" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="rooms" required="false" type="java.lang.Boolean" %>
<%@ attribute name="now" required="false" type="java.time.LocalDateTime" %>
<%@ attribute name="pick" required="false" %>
<%@ attribute name="moving" required="false" type="java.lang.Integer" %>
<div class="board-box" tabindex="0" role="region" aria-label="${f:t(label)}">
<table class="board">
    <colgroup><col class="names"><col span="${2 * fn:length(board.hours)}"></colgroup>
    <thead><tr><th scope="col"><span class="hidden">${f:t(rooms ? 'Room' : 'Doctor')}</span></th>
        <c:forEach items="${board.hours}" var="hour"><th scope="col" colspan="2"<c:if test="${not empty now and now.hour eq hour.hour and now.dayOfYear eq hour.dayOfYear}"> class="now"</c:if>>${f:hour(hour)}</th></c:forEach></tr></thead>
    <tbody>
    <c:forEach items="${board.rows}" var="row">
        <tr<c:if test="${not rooms}"> class="tone-${f:tone(row.id)}"</c:if>><th scope="row"><bdi><c:out value="${f:t(row.name)}"/></bdi></th>
            <c:forEach items="${row.cells}" var="cell">
                <td class="${cell.at.minute eq 0 ? 'sharp' : ''}${cell.open ? ' open' : ''}"<c:if test="${cell.span gt 1}"> colspan="${cell.span}"</c:if>><c:choose>
                    <c:when test="${not empty cell.visit}">
                        <c:set var="v" value="${cell.visit}"/>
                        <a class="piece visit ${v.inside ? 'inside' : v.waiting ? 'waiting' : fn:toLowerCase(v.status)}" href="${me.role eq 'DOCTOR' ? 'visit?id='.concat(v.id) : 'patient?id='.concat(v.patient.id)}"
                           title="${f:time(v.startsAt)}&#32;<c:out value="${v.patient.name}"/>"><strong aria-hidden="true"><c:out value="${f:initials(v.patient.name)}"/></strong><span class="hidden">${f:time(v.startsAt)}&#32;<c:out value="${v.patient.name}"/></span></a>
                    </c:when>
                    <c:when test="${not empty cell.operation}">
                        <c:set var="o" value="${cell.operation}"/>
                        <a class="piece tone-${f:tone(o.doctor.id)}&#32;${fn:toLowerCase(o.status)}${o.id eq moving ? ' moving' : ''}" href="${me.role eq 'DOCTOR' ? 'operations#o' : 'operations?day='.concat(o.startsAt.toLocalDate()).concat('#o')}${o.id}"
                           title="${f:time(o.startsAt)}&#32;<c:out value="${f:t(o.name)}"/>, <c:out value="${o.patient.name}"/>"><c:choose>
                            <c:when test="${cell.span eq 1}"><m:icon name="operations"/><span class="hidden"><c:out value="${f:t(o.name)}"/></span></c:when>
                            <c:otherwise><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong><span><bdi><c:out value="${rooms ? f:t(o.doctor.name) : f:t(o.room.name)}"/></bdi></span></c:otherwise></c:choose></a>
                    </c:when>
                    <c:when test="${cell.open and not empty pick}">
                        <a class="pick" href="${pick}&amp;roomId=${row.id}&amp;at=${cell.at.toLocalTime()}#plan" data-room="${row.id}" data-at="${cell.at.toLocalTime()}" title="${f:time(cell.at)}"><m:icon name="plus"/><span class="hidden"><c:out value="${f:t(row.name)}"/>&#32;${f:time(cell.at)}</span></a>
                    </c:when>
                </c:choose></td>
            </c:forEach></tr>
    </c:forEach>
    </tbody>
</table>
</div>
