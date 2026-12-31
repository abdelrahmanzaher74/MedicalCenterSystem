<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ attribute name="value" required="true" %>
<span class="status ${fn:toLowerCase(value)}">${value eq 'NO_SHOW' ? 'Did not come' : value eq 'DONE' ? 'Done' : value eq 'CANCELLED' ? 'Cancelled' : 'Booked'}</span>
