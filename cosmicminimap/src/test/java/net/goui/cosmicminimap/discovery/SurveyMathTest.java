package net.goui.cosmicminimap.discovery;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SurveyMathTest {
    @Test void rangeAndFacingUseEyeSpaceInAllThreeDimensions() {
        assertTrue(SurveyMath.inSight(0,0,16,0,0,1,false));
        assertFalse(SurveyMath.inSight(0,0,16.01,0,0,1,false));
        assertFalse(SurveyMath.inSight(0,2,16,0,0,1,false));
        assertFalse(SurveyMath.inSight(0,0,-3,0,0,1,false));
        assertTrue(SurveyMath.inSight(0,0,-3,0,0,-1,false));
        assertTrue(SurveyMath.inSight(0,-1.6,0,0,0,1,true));
    }

    @Test void stairsAndAirborneTicksHoldPreviousLanding() {
        int floor=SurveyMath.landing(Integer.MIN_VALUE,-5,false,true);
        assertEquals(-5,SurveyMath.landing(floor,-4,true,true));
        assertEquals(-5,SurveyMath.landing(floor,-3,false,false));
        assertEquals(-2,SurveyMath.landing(floor,-2,false,true));
        assertEquals(-2,SurveyMath.landing(-2,-3,true,true));
    }
}
