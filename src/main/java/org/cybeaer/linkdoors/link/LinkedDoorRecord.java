package org.cybeaer.linkdoors.link;

public record LinkedDoorRecord(LinkedDoorEndpoint first, LinkedDoorEndpoint second) {
	public boolean isComplete() {
		return first != null && second != null;
	}
}
