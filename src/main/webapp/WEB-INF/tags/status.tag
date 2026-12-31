<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%@ attribute name="value" required="true" %>
<span class="status ${fn:toLowerCase(value)}">${f:t(value eq 'NO_SHOW' ? 'Did not come' : value eq 'DONE' ? 'Done' : value eq 'CANCELLED' ? 'Cancelled'
    : value eq 'WAITING' ? 'Waiting' : value eq 'INSIDE' ? 'With the doctor' : value eq 'REQUESTED' ? 'Needs a time' : value eq 'PLANNED' ? 'Planned'
    : value eq 'RUNNING' ? 'Running now' : value eq 'URGENT' ? 'Urgent' : 'Booked')}</span>
